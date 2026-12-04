package com.example.pdvasgard.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ProductEntity::class,
        ComandaEntity::class,
        ComandaItemEntity::class,
        ComandaMovementEntity::class,
        ComandaPaymentEntity::class,
        OperatorEntity::class,
        WorkDayEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao

    abstract fun comandaDao(): ComandaDao

    abstract fun operatorDao(): OperatorDao

    abstract fun workDayDao(): WorkDayDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** v1 -> v2: adiciona as tabelas de comandas sem tocar nos produtos. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `comandas` (" +
                        "`id` INTEGER NOT NULL, `playerName` TEXT NOT NULL, `playerPhone` TEXT NOT NULL, " +
                        "`openedAt` INTEGER NOT NULL, `closedAt` INTEGER, `isOpen` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `comanda_items` (" +
                        "`id` INTEGER NOT NULL, `comandaId` INTEGER NOT NULL, `productId` INTEGER, " +
                        "`description` TEXT NOT NULL, `unitPrice` REAL NOT NULL, `quantity` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), FOREIGN KEY(`comandaId`) REFERENCES `comandas`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_comanda_items_comandaId` ON `comanda_items` (`comandaId`)")
            }
        }

        /** v2 -> v3: quem abriu/pagou a comanda, equipe e registro de remoções. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `comandas` ADD COLUMN `openedBy` TEXT")
                db.execSQL("ALTER TABLE `comandas` ADD COLUMN `paymentMethod` TEXT")
                db.execSQL("ALTER TABLE `comandas` ADD COLUMN `paidTotal` REAL")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `operators` (" +
                        "`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `role` TEXT NOT NULL, " +
                        "`pin` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `comanda_movements` (" +
                        "`id` INTEGER NOT NULL, `comandaId` INTEGER NOT NULL, `description` TEXT NOT NULL, " +
                        "`quantity` INTEGER NOT NULL, `amount` REAL NOT NULL, `authorizedBy` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`comandaId`) REFERENCES `comandas`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_comanda_movements_comandaId` ON `comanda_movements` (`comandaId`)")
            }
        }

        /** v3 -> v4: abertura/fechamento do dia e vínculo das comandas com o dia. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `work_days` (" +
                        "`id` INTEGER NOT NULL, `openedAt` INTEGER NOT NULL, `closedAt` INTEGER, " +
                        "`openedBy` TEXT NOT NULL, `closedBy` TEXT, `openingCash` REAL, `closingCash` REAL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL("ALTER TABLE `comandas` ADD COLUMN `dayId` INTEGER")
            }
        }

        /**
         * v4 -> v5: aluguel do campo vem do cadastro de Produtos, em dois preços
         * (avulso e lista). Assim o valor pode ser reajustado sem mudar o código.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT INTO products (name, price, stockQuantity, category) " +
                        "SELECT 'Aluguel do campo', 30.0, 999, 'Aluguel/Serviços' " +
                        "WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Aluguel do campo')"
                )
                db.execSQL(
                    "INSERT INTO products (name, price, stockQuantity, category) " +
                        "SELECT 'Aluguel do campo (lista)', 20.0, 999, 'Aluguel/Serviços' " +
                        "WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Aluguel do campo (lista)')"
                )
            }
        }

        /**
         * v5 -> v6: tipo da comanda (jogador/visitante), pagamentos da comanda (aluguel na
         * abertura, saldo no fechamento e devoluções) e marca do aluguel nos itens.
         * Os pagamentos das comandas já fechadas são copiados de paidTotal/paymentMethod,
         * para o relatório continuar igual.
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `comandas` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'JOGADOR'")
                db.execSQL("ALTER TABLE `comanda_items` ADD COLUMN `isRental` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE `comanda_items` SET `isRental` = 1 WHERE `productId` IS NULL " +
                        "AND (`description` = 'Aluguel do campo' OR `description` = 'Aluguel do campo (lista)')"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `comanda_payments` (" +
                        "`id` INTEGER NOT NULL, `comandaId` INTEGER NOT NULL, `method` TEXT NOT NULL, " +
                        "`amount` REAL NOT NULL, `kind` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "`authorizedBy` TEXT, PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`comandaId`) REFERENCES `comandas`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_comanda_payments_comandaId` ON `comanda_payments` (`comandaId`)")
                db.execSQL(
                    "INSERT INTO comanda_payments (comandaId, method, amount, kind, createdAt, authorizedBy) " +
                        "SELECT id, paymentMethod, paidTotal, 'PAGAMENTO', COALESCE(closedAt, openedAt), NULL " +
                        "FROM comandas WHERE isOpen = 0 AND paymentMethod IS NOT NULL AND paidTotal IS NOT NULL AND paidTotal > 0"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "asgard_pdv_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateInitialData(database.productDao())
                    }
                }
            }

            private suspend fun populateInitialData(dao: ProductDao) {
                val initialProducts = listOf(
                    ProductEntity(name = "BBs 0.20g (Pacote 1000un)", price = 45.0, stockQuantity = 50, category = "Consumíveis"),
                    ProductEntity(name = "BBs 0.25g (Pacote 1000un)", price = 50.0, stockQuantity = 40, category = "Consumíveis"),
                    ProductEntity(name = "Green Gas (Cilindro)", price = 65.0, stockQuantity = 25, category = "Consumíveis"),
                    ProductEntity(name = "Cilindro CO2 12g", price = 6.0, stockQuantity = 100, category = "Consumíveis"),
                    ProductEntity(name = "Energético Monster / RedBull", price = 12.0, stockQuantity = 30, category = "Bebidas"),
                    ProductEntity(name = "Cerveja Lata (Gelada)", price = 8.0, stockQuantity = 48, category = "Bebidas"),
                    ProductEntity(name = "Refrigerante Lata", price = 6.0, stockQuantity = 40, category = "Bebidas"),
                    ProductEntity(name = "Água Mineral 500ml", price = 4.0, stockQuantity = 60, category = "Bebidas"),
                    ProductEntity(name = "Locação Fuzil AEG + Máscara", price = 50.0, stockQuantity = 10, category = "Aluguel/Serviços"),
                    ProductEntity(name = "Taxa de Jogo (Entry Fee)", price = 30.0, stockQuantity = 999, category = "Aluguel/Serviços"),
                    ProductEntity(name = "Aluguel do campo", price = 30.0, stockQuantity = 999, category = "Aluguel/Serviços"),
                    ProductEntity(name = "Aluguel do campo (lista)", price = 20.0, stockQuantity = 999, category = "Aluguel/Serviços")
                )
                for (product in initialProducts) {
                    dao.insertProduct(product)
                }
            }
        }
    }
}
