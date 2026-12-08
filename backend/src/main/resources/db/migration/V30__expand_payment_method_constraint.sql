-- V30: Expand payment_transaction payment_method constraint to support all Chapa, Ethiopian bank, mobile wallet, and card rails
ALTER TABLE payment_transaction DROP CONSTRAINT IF EXISTS chk_payment_method;
ALTER TABLE payment_transaction ADD CONSTRAINT chk_payment_method
    CHECK (payment_method IN (
        'TELEBIRR',
        'CBE_BIRR',
        'CBEBIRR',
        'AWASH_BIRR',
        'AWASHBIRR',
        'AWASH_BANK',
        'COOPAY_EBIRR',
        'COOPAY',
        'COOP',
        'MPESA',
        'CARD',
        'CREDIT_CARD',
        'DEBIT_CARD',
        'BOA_CARD',
        'CBE_TRANSFER',
        'AMOLE',
        'ENAT_BANK',
        'AMHARA_BANK',
        'PAYPAL',
        'CHAPA',
        'SANDBOX_SIMULATED',
        'PLATFORM_WALLET'
    ));
