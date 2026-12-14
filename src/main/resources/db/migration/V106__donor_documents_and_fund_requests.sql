-- Pieces d'une convention (convention signee, budget annexe) et demande de tranche (appel de fonds).

alter table fin_donor_agreements
    add column document_ids text not null default '[]';

alter table fin_donor_tranches
    add column request_status varchar(20),
    add column request_from date,
    add column request_to date,
    add column request_note text,
    add column request_document_ids text not null default '[]',
    add column requested_at timestamptz,
    add column requested_by uuid,
    add column sent_at date,
    add column sent_by uuid;

alter table fin_donor_tranches
    add constraint fin_donor_tranches_request_status_chk
    check (request_status is null or request_status in ('PREPARED', 'SENT'));
