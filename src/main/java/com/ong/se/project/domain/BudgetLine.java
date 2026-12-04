// Entite JPA des lignes budgetaires (A2.10 MVP).
package com.ong.se.project.domain;
import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name = "budget_lines")
public class BudgetLine {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
    @Column(nullable=false,length=60) private String code;
    @Column(nullable=false,length=255) private String label;
    @Column(name="planned_amount", nullable=false, precision=19, scale=2) private BigDecimal plannedAmount = BigDecimal.ZERO;
    @Column(name="committed_amount", nullable=false, precision=19, scale=2) private BigDecimal committedAmount = BigDecimal.ZERO;
    @Column(name="actual_amount", nullable=false, precision=19, scale=2) private BigDecimal actualAmount = BigDecimal.ZERO;
    @Column(nullable=false,length=10) private String currency = "XOF";
    @Column(name="period_label", length=60) private String periodLabel;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected BudgetLine() {}
    public BudgetLine(ProjectRef project, String code, String label){ this.project=project; this.code=code; this.label=label; }
    @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; updatedAt=now; if(currency==null) currency="XOF"; }
    @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
    public UUID getId(){return id;} public ProjectRef getProject(){return project;} public String getCode(){return code;} public void setCode(String code){this.code=code;}
    public String getLabel(){return label;} public void setLabel(String label){this.label=label;}
    public BigDecimal getPlannedAmount(){return plannedAmount;} public void setPlannedAmount(BigDecimal plannedAmount){this.plannedAmount=plannedAmount;}
    public BigDecimal getCommittedAmount(){return committedAmount;} public void setCommittedAmount(BigDecimal committedAmount){this.committedAmount=committedAmount;}
    public BigDecimal getActualAmount(){return actualAmount;} public void setActualAmount(BigDecimal actualAmount){this.actualAmount=actualAmount;}
    public String getCurrency(){return currency;} public void setCurrency(String currency){this.currency=currency;}
    public String getPeriodLabel(){return periodLabel;} public void setPeriodLabel(String periodLabel){this.periodLabel=periodLabel;}
    public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
