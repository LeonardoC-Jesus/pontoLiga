package br.com.calabotics.pontoliga.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "transacoes_originais")
@Immutable
public class TransacaoOriginal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "transacao_id")
    private Transacao transacao;
    @Column(nullable = false, updatable = false, columnDefinition = "text")
    private String payload;
    @Column(nullable = false, updatable = false)
    private Instant recebidoEm;

    protected TransacaoOriginal() {}

    public TransacaoOriginal(Transacao transacao, String payload) {
        this.transacao = transacao;
        this.payload = payload;
        this.recebidoEm = Instant.now();
    }

    public String getPayload() { return payload; }
}
