-- AlterTable: clima a la hora del incidente (opcional; los incidentes anteriores quedan en NULL)
ALTER TABLE `Incidente` ADD COLUMN `clima` JSON NULL;
