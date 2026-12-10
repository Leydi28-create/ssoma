-- AlterTable
ALTER TABLE `Incidente` ADD COLUMN `clienteId` VARCHAR(64) NULL;

-- AlterTable
ALTER TABLE `Inspeccion` ADD COLUMN `clienteId` VARCHAR(64) NULL;

-- CreateIndex
CREATE UNIQUE INDEX `Incidente_clienteId_key` ON `Incidente`(`clienteId`);

-- CreateIndex
CREATE UNIQUE INDEX `Inspeccion_clienteId_key` ON `Inspeccion`(`clienteId`);

