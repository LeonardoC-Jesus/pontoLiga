-- Rodar uma vez, depois que a aplicacao criar as tabelas
CREATE OR REPLACE FUNCTION bloquear_alteracao() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Dados originais nao podem ser alterados nem apagados';
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE TRIGGER trg_original_imutavel
    BEFORE UPDATE OR DELETE ON transacoes_originais
    FOR EACH ROW EXECUTE FUNCTION bloquear_alteracao();
