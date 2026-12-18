DO $$
BEGIN
    IF to_regclass('public.job_opportunities') IS NOT NULL THEN
        ALTER TABLE public.job_opportunities
            DROP CONSTRAINT IF EXISTS job_opportunities_source_provider_check;

        ALTER TABLE public.job_opportunities
            ADD CONSTRAINT job_opportunities_source_provider_check
                CHECK (source_provider IN ('GREENHOUSE', 'LEVER', 'USER_SUBMITTED_PAGE'));
    END IF;
END
$$;
