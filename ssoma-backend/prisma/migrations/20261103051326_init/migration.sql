-- CreateTable
CREATE TABLE `Usuario` (
    `id` INTEGER NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(120) NOT NULL,
    `email` VARCHAR(150) NOT NULL,
    `password` VARCHAR(255) NOT NULL,
    `rol` ENUM('ADMIN', 'JEFE_SEGURIDAD', 'SUPERVISOR', 'CAMPO') NOT NULL DEFAULT 'CAMPO',
    `activo` BOOLEAN NOT NULL DEFAULT true,
    `creadoEn` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    UNIQUE INDEX `Usuario_email_key`(`email`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `Obra` (
    `id` INTEGER NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(150) NOT NULL,
    `ubicacion` VARCHAR(255) NULL,
    `lat` DOUBLE NULL,
    `lng` DOUBLE NULL,

    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `Trabajador` (
    `id` INTEGER NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(120) NOT NULL,
    `area` VARCHAR(100) NULL,
    `codigoQr` VARCHAR(100) NOT NULL,
    `activo` BOOLEAN NOT NULL DEFAULT true,
    `obraId` INTEGER NOT NULL,

    UNIQUE INDEX `Trabajador_codigoQr_key`(`codigoQr`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `Inspeccion` (
    `id` INTEGER NOT NULL AUTO_INCREMENT,
    `tipo` ENUM('ZANJA', 'ESPACIO_CONFINADO', 'EPP', 'VEHICULAR') NOT NULL,
    `estado` ENUM('EN_REVISION', 'APROBADO') NOT NULL DEFAULT 'EN_REVISION',
    `lat` DOUBLE NULL,
    `lng` DOUBLE NULL,
    `observaciones` TEXT NULL,
    `firma` LONGTEXT NULL,
    `datos` JSON NULL,
    `creadoEn` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `usuarioId` INTEGER NOT NULL,
    `obraId` INTEGER NOT NULL,
    `trabajadorId` INTEGER NULL,

    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `DetalleChecklist` (
    `id` INTEGER NOT NULL AUTO_INCREMENT,
    `item` VARCHAR(150) NOT NULL,
    `cumple` BOOLEAN NOT NULL,
    `inspeccionId` INTEGER NOT NULL,

    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `MedicionGas` (
    `id` INTEGER NOT NULL AUTO_INCREMENT,
    `h2s` DOUBLE NOT NULL,
    `o2` DOUBLE NOT NULL,
    `lel` DOUBLE NOT NULL,
    `horaIngreso` DATETIME(3) NOT NULL,
    `horaSalida` DATETIME(3) NULL,
    `inspeccionId` INTEGER NOT NULL,

    UNIQUE INDEX `MedicionGas_inspeccionId_key`(`inspeccionId`),
    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `Incidente` (
    `id` INTEGER NOT NULL AUTO_INCREMENT,
    `tipo` ENUM('ACCIDENTE', 'CASI_ACCIDENTE') NOT NULL,
    `gravedad` ENUM('LEVE', 'MODERADO', 'SEVERO') NOT NULL,
    `descripcion` TEXT NOT NULL,
    `lat` DOUBLE NULL,
    `lng` DOUBLE NULL,
    `estado` ENUM('EN_REVISION', 'APROBADO') NOT NULL DEFAULT 'EN_REVISION',
    `fecha` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `usuarioId` INTEGER NOT NULL,
    `obraId` INTEGER NOT NULL,

    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- CreateTable
CREATE TABLE `Evidencia` (
    `id` INTEGER NOT NULL AUTO_INCREMENT,
    `url` VARCHAR(500) NOT NULL,
    `creadoEn` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `inspeccionId` INTEGER NULL,
    `incidenteId` INTEGER NULL,

    PRIMARY KEY (`id`)
) DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- AddForeignKey
ALTER TABLE `Trabajador` ADD CONSTRAINT `Trabajador_obraId_fkey` FOREIGN KEY (`obraId`) REFERENCES `Obra`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `Inspeccion` ADD CONSTRAINT `Inspeccion_usuarioId_fkey` FOREIGN KEY (`usuarioId`) REFERENCES `Usuario`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `Inspeccion` ADD CONSTRAINT `Inspeccion_obraId_fkey` FOREIGN KEY (`obraId`) REFERENCES `Obra`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `Inspeccion` ADD CONSTRAINT `Inspeccion_trabajadorId_fkey` FOREIGN KEY (`trabajadorId`) REFERENCES `Trabajador`(`id`) ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `DetalleChecklist` ADD CONSTRAINT `DetalleChecklist_inspeccionId_fkey` FOREIGN KEY (`inspeccionId`) REFERENCES `Inspeccion`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `MedicionGas` ADD CONSTRAINT `MedicionGas_inspeccionId_fkey` FOREIGN KEY (`inspeccionId`) REFERENCES `Inspeccion`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `Incidente` ADD CONSTRAINT `Incidente_usuarioId_fkey` FOREIGN KEY (`usuarioId`) REFERENCES `Usuario`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `Incidente` ADD CONSTRAINT `Incidente_obraId_fkey` FOREIGN KEY (`obraId`) REFERENCES `Obra`(`id`) ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `Evidencia` ADD CONSTRAINT `Evidencia_inspeccionId_fkey` FOREIGN KEY (`inspeccionId`) REFERENCES `Inspeccion`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE `Evidencia` ADD CONSTRAINT `Evidencia_incidenteId_fkey` FOREIGN KEY (`incidenteId`) REFERENCES `Incidente`(`id`) ON DELETE CASCADE ON UPDATE CASCADE;
