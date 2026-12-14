package br.gov.sus.agora.unidades.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

/** Especialidade atendida (ex.: PEDIATRIA). Serve só como filtro, não entra no cálculo de espera. */
@Entity
@Table(name = "especialidade")
public class Especialidade {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 40, updatable = false)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false)
    private boolean ativa = true;

    protected Especialidade() {
    }

    public Especialidade(String codigo, String nome) {
        this.codigo = Objects.requireNonNull(codigo, "codigo");
        this.nome = Objects.requireNonNull(nome, "nome");
    }

    public UUID getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void setNome(String nome) {
        this.nome = Objects.requireNonNull(nome, "nome");
    }

    public void setAtiva(boolean ativa) {
        this.ativa = ativa;
    }

    /** Igualdade pelo código, que é a chave natural, único e imutável. */
    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Especialidade outra && codigo.equals(outra.getCodigo()));
    }

    @Override
    public int hashCode() {
        return codigo.hashCode();
    }
}
