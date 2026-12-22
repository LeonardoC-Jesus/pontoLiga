package br.com.calabotics.pontoliga.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "contas_bancarias")
public class ContaBancaria {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 64)
    private String pluggyAccountId;

    protected ContaBancaria() {}

    public ContaBancaria(String pluggyAccountId) {
        this.pluggyAccountId = pluggyAccountId;
    }

    public String getPluggyAccountId() { return pluggyAccountId; }
}
