-- Circuit court de la depense : demande, approbation, paiement.
-- Les depenses en cours passent a l'etat equivalent du nouveau circuit.

-- Pas encore engagees : elles attendent l'approbation.
update fin_expenses set status = 'SUBMITTED', updated_at = now()
 where status in ('IMPUTED', 'CHECKED');

-- Bon de commande signe (vise ou non, livre ou non) : engagees, a payer.
update fin_expenses set status = 'VALIDATED', updated_at = now()
 where status in ('COMMITTED', 'ENDORSED', 'DELIVERED');
