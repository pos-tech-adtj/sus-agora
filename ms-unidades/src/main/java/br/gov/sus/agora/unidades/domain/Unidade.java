package br.gov.sus.agora.unidades.domain;

import br.gov.sus.agora.commons.erro.RegraNegocioException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Unidade de saúde (UPA, UBS ou pronto-socorro), identificada pelo código CNES.
 * Sem dados pessoais: só o que o cidadão precisa para escolher onde ir.
 */
@Entity
@Table(name = "unidade")
public class Unidade {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "codigo_cnes", nullable = false, unique = true, length = 7, updatable = false)
    private String codigoCnes;

    @Column(nullable = false, length = 150)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private TipoUnidade tipo;

    @Enumerated(EnumType.STRING)
    @Column(length = 3)
    private PorteUnidade porte;

    @Column(nullable = false, length = 150)
    private String logradouro;

    @Column(length = 10)
    private String numero;

    @Column(length = 80)
    private String bairro;

    @Column(nullable = false, length = 80)
    private String municipio;

    @Column(name = "codigo_ibge", nullable = false, length = 7)
    private String codigoIbge;

    @Column(nullable = false, length = 2)
    private String uf;

    @Column(length = 8)
    private String cep;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(length = 20)
    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_operacao", nullable = false, length = 10)
    private StatusOperacao statusOperacao = StatusOperacao.ABERTA;

    @Column(name = "funciona_24h", nullable = false)
    private boolean funciona24h;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem_dado", nullable = false, length = 8)
    private OrigemDado origemDado = OrigemDado.MANUAL;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "unidade", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("diaSemana, abre")
    private List<UnidadeHorario> horarios = new ArrayList<>();

    @ManyToMany
    @JoinTable(
            name = "unidade_especialidade",
            joinColumns = @JoinColumn(name = "unidade_id"),
            inverseJoinColumns = @JoinColumn(name = "especialidade_id"))
    private Set<Especialidade> especialidades = new HashSet<>();

    protected Unidade() {
    }

    public Unidade(String codigoCnes, String nome, TipoUnidade tipo, PorteUnidade porte) {
        this.codigoCnes = Objects.requireNonNull(codigoCnes, "codigoCnes");
        this.nome = Objects.requireNonNull(nome, "nome");
        classificar(tipo, porte);
    }

    /** Define tipo e porte juntos, porque o porte válido depende do tipo. */
    public void classificar(TipoUnidade tipo, PorteUnidade porte) {
        Objects.requireNonNull(tipo, "tipo");
        if (!tipo.aceitaPorte(porte)) {
            throw new RegraNegocioException("Porte " + porte + " não é válido para unidade do tipo " + tipo);
        }
        this.tipo = tipo;
        this.porte = porte;
    }

    public void definirEndereco(String logradouro, String numero, String bairro, String municipio,
                                String codigoIbge, String uf, String cep) {
        this.logradouro = Objects.requireNonNull(logradouro, "logradouro");
        this.numero = numero;
        this.bairro = bairro;
        this.municipio = Objects.requireNonNull(municipio, "municipio");
        this.codigoIbge = Objects.requireNonNull(codigoIbge, "codigoIbge");
        this.uf = Objects.requireNonNull(uf, "uf");
        this.cep = cep;
    }

    public void definirLocalizacao(BigDecimal latitude, BigDecimal longitude) {
        this.latitude = Objects.requireNonNull(latitude, "latitude");
        this.longitude = Objects.requireNonNull(longitude, "longitude");
    }

    public void adicionarHorario(DayOfWeek diaSemana, LocalTime abre, LocalTime fecha) {
        horarios.add(new UnidadeHorario(this, diaSemana, abre, fecha));
    }

    /** Substitui todos os horários (usado pelo PUT, que atualiza a unidade inteira). */
    public void limparHorarios() {
        horarios.clear();
    }

    public void substituirEspecialidades(Collection<Especialidade> novas) {
        especialidades.clear();
        especialidades.addAll(novas);
    }

    public UUID getId() {
        return id;
    }

    public String getCodigoCnes() {
        return codigoCnes;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = Objects.requireNonNull(nome, "nome");
    }

    public TipoUnidade getTipo() {
        return tipo;
    }

    public PorteUnidade getPorte() {
        return porte;
    }

    public String getLogradouro() {
        return logradouro;
    }

    public String getNumero() {
        return numero;
    }

    public String getBairro() {
        return bairro;
    }

    public String getMunicipio() {
        return municipio;
    }

    public String getCodigoIbge() {
        return codigoIbge;
    }

    public String getUf() {
        return uf;
    }

    public String getCep() {
        return cep;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public StatusOperacao getStatusOperacao() {
        return statusOperacao;
    }

    public void setStatusOperacao(StatusOperacao statusOperacao) {
        this.statusOperacao = Objects.requireNonNull(statusOperacao, "statusOperacao");
    }

    public boolean isFunciona24h() {
        return funciona24h;
    }

    public void setFunciona24h(boolean funciona24h) {
        this.funciona24h = funciona24h;
    }

    public OrigemDado getOrigemDado() {
        return origemDado;
    }

    public void setOrigemDado(OrigemDado origemDado) {
        this.origemDado = Objects.requireNonNull(origemDado, "origemDado");
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<UnidadeHorario> getHorarios() {
        return Collections.unmodifiableList(horarios);
    }

    public Set<Especialidade> getEspecialidades() {
        return Collections.unmodifiableSet(especialidades);
    }
}
