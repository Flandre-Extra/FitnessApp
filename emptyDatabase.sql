USE fitness_app;

SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE sport_plan;
TRUNCATE TABLE sport_record;
TRUNCATE TABLE step_record;
TRUNCATE TABLE user;

SET FOREIGN_KEY_CHECKS = 1;

SELECT 'user' AS table_name, COUNT(*) AS row_count FROM user
UNION ALL
SELECT 'step_record', COUNT(*) FROM step_record
UNION ALL
SELECT 'sport_record', COUNT(*) FROM sport_record
UNION ALL
SELECT 'sport_plan', COUNT(*) FROM sport_plan
UNION ALL
SELECT 'sport_action', COUNT(*) FROM sport_action;

SELECT table_name, auto_increment
FROM information_schema.tables
WHERE table_schema = 'fitness_app'
  AND table_name IN ('user','step_record','sport_record','sport_plan','sport_action')
ORDER BY table_name;