-- V82 : libelles accentues du plan de comptes et des journaux par defaut (M11).
--
-- Seuls les libelles encore identiques a la version d'origine sont mis a jour : un libelle
-- modifie par l'organisation est conserve.

UPDATE fin_accounts SET label = 'Résultat net de l''exercice' WHERE is_reference AND number = '130' AND label = 'Resultat net de l''exercice';
UPDATE fin_accounts SET label = 'Matériel et mobilier' WHERE is_reference AND number = '244' AND label = 'Materiel et mobilier';
UPDATE fin_accounts SET label = 'Matériel de transport' WHERE is_reference AND number = '245' AND label = 'Materiel de transport';
UPDATE fin_accounts SET label = 'Amortissements du matériel' WHERE is_reference AND number = '284' AND label = 'Amortissements du materiel';
UPDATE fin_accounts SET label = 'Personnel, rémunérations dues' WHERE is_reference AND number = '422' AND label = 'Personnel, remunerations dues';
UPDATE fin_accounts SET label = 'Sécurité sociale' WHERE is_reference AND number = '431' AND label = 'Securite sociale';
UPDATE fin_accounts SET label = 'État, impôts retenus à la source' WHERE is_reference AND number = '447' AND label = 'Etat, impots retenus a la source';
UPDATE fin_accounts SET label = 'Bailleurs, fonds reçus à affecter (à valider)' WHERE is_reference AND number = '458' AND label = 'Bailleurs, fonds recus a affecter (a valider)';
UPDATE fin_accounts SET label = 'Achats de matières et fournitures' WHERE is_reference AND number = '604' AND label = 'Achats de matieres et fournitures';
UPDATE fin_accounts SET label = 'Autres achats (eau, électricité, carburant)' WHERE is_reference AND number = '605' AND label = 'Autres achats (eau, electricite, carburant)';
UPDATE fin_accounts SET label = 'Voyages et déplacements' WHERE is_reference AND number = '6181' AND label = 'Voyages et deplacements';
UPDATE fin_accounts SET label = 'Entretien, réparations et maintenance' WHERE is_reference AND number = '624' AND label = 'Entretien, reparations et maintenance';
UPDATE fin_accounts SET label = 'Frais de télécommunications' WHERE is_reference AND number = '628' AND label = 'Frais de telecommunications';
UPDATE fin_accounts SET label = 'Honoraires et rémunérations d''intermédiaires' WHERE is_reference AND number = '632' AND label = 'Honoraires et remunerations d''intermediaires';
UPDATE fin_accounts SET label = 'Formation du personnel et des bénéficiaires' WHERE is_reference AND number = '633' AND label = 'Formation du personnel et des beneficiaires';
UPDATE fin_accounts SET label = 'Impôts et taxes' WHERE is_reference AND number = '641' AND label = 'Impots et taxes';
UPDATE fin_accounts SET label = 'Rémunérations du personnel' WHERE is_reference AND number = '661' AND label = 'Remunerations du personnel';
UPDATE fin_accounts SET label = 'Subventions d''exploitation des bailleurs (à valider)' WHERE is_reference AND number = '711' AND label = 'Subventions d''exploitation des bailleurs (a valider)';
UPDATE fin_accounts SET label = 'Dons et libéralités reçus' WHERE is_reference AND number = '756' AND label = 'Dons et liberalites recus';
UPDATE fin_accounts SET label = 'Intérêts et produits financiers' WHERE is_reference AND number = '771' AND label = 'Interets et produits financiers';
UPDATE fin_journals SET label = 'Opérations diverses' WHERE code = 'OD' AND label = 'Operations diverses';
