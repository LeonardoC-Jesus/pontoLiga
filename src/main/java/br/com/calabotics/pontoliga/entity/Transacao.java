package br.com.calabotics.pontoliga.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Somente a importacao altera uma transacao: a API nao tem rotas de escrita. */
@Entity
@Table(name = "transacoes")
public class Transacao {
    public enum Tipo { ENTRADA, SAIDA }
    public enum Status { PENDENTE, EFETIVADA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "conta_id")
    private ContaBancaria conta;

    @Column(nullable = false, unique = true, length = 64)
    private String pluggyId;

    private String providerId;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false)
    private Instant dataHora;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Tipo tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status;

    @Column(nullable = false, columnDefinition = "text")
    private String descricao;

    @Column(columnDefinition = "text")
    private String descricaoOriginal;

    private String categoria;

    private String metodoPagamento;

    private String pagador;

    private String recebedor;

    private Instant removidaEm;

    public Long getId() { return id; }

    public ContaBancaria getConta() { return conta; }
    public void setConta(ContaBancaria conta) { this.conta = conta; }

    public String getPluggyId() { return pluggyId; }
    public void setPluggyId(String pluggyId) { this.pluggyId = pluggyId; }

    public String getProviderId() { return providerId; }
    public void setProviderId(String providerId) { this.providerId = providerId; }

    public LocalDate getData() { return data; }
    public void setData(LocalDate data) { this.data = data; }

    public Instant getDataHora() { return dataHora; }
    public void setDataHora(Instant dataHora) { this.dataHora = dataHora; }

    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }

    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public String getDescricaoOriginal() { return descricaoOriginal; }
    public void setDescricaoOriginal(String descricaoOriginal) { this.descricaoOriginal = descricaoOriginal; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getMetodoPagamento() { return metodoPagamento; }
    public void setMetodoPagamento(String metodoPagamento) { this.metodoPagamento = metodoPagamento; }

    public String getPagador() { return pagador; }
    public void setPagador(String pagador) { this.pagador = pagador; }

    public String getRecebedor() { return recebedor; }
    public void setRecebedor(String recebedor) { this.recebedor = recebedor; }

    public Instant getRemovidaEm() { return removidaEm; }
    public void setRemovidaEm(Instant removidaEm) { this.removidaEm = removidaEm; }
}
