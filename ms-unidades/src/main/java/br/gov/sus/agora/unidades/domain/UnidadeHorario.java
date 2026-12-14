package br.gov.sus.agora.unidades.domain;

import br.gov.sus.agora.commons.erro.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

/** Turno de funcionamento num dia da semana. Turno que vira a noite não é suportado: use funciona24h. */
@Entity
@Table(name = "unidade_horario")
public class UnidadeHorario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unidade_id", nullable = false)
    private Unidade unidade;

    @Convert(converter = DiaSemanaConverter.class)
    @Column(name = "dia_semana", nullable = false)
    private DayOfWeek diaSemana;

    @Column(nullable = false)
    private LocalTime abre;

    @Column(nullable = false)
    private LocalTime fecha;

    protected UnidadeHorario() {
    }

    UnidadeHorario(Unidade unidade, DayOfWeek diaSemana, LocalTime abre, LocalTime fecha) {
        this.unidade = Objects.requireNonNull(unidade, "unidade");
        this.diaSemana = Objects.requireNonNull(diaSemana, "diaSemana");
        this.abre = Objects.requireNonNull(abre, "abre");
        this.fecha = Objects.requireNonNull(fecha, "fecha");
        if (!fecha.isAfter(abre)) {
            throw new RegraNegocioException("O horário de fechamento deve ser depois da abertura (" + diaSemana + ")");
        }
    }

    public UUID getId() {
        return id;
    }

    public Unidade getUnidade() {
        return unidade;
    }

    public DayOfWeek getDiaSemana() {
        return diaSemana;
    }

    public LocalTime getAbre() {
        return abre;
    }

    public LocalTime getFecha() {
        return fecha;
    }
}
