-- =====================================================================
-- V3: la descripción de una incidencia pasa de 100 a 500 caracteres.
-- Ampliar un VARCHAR en PostgreSQL no reescribe la tabla ni pierde datos.
-- =====================================================================
ALTER TABLE incidents ALTER COLUMN description TYPE VARCHAR(500);
