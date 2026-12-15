UPDATE transactions SET status='RESTORED' WHERE status='RS';

UPDATE transactions SET status='PENDING' WHERE status='PN';

UPDATE transactions SET status='UNRECONCILED' WHERE status='UR';
