-- Correction de V93 : les régions de référence sont nigériennes (Niamey, Tahoua,
-- Zinder…), pas burkinabè. Le pays créé par défaut devient donc le Niger.
-- Ne touche le pays que s'il n'a pas déjà été renommé à la main.
UPDATE countries
   SET code = 'NE', name = 'Niger', version = version + 1
 WHERE code = 'BF' AND name = 'Burkina Faso';
