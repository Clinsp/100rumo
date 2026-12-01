package com.jjcompany.a100rumo;

/**
 * Classe modelo que representa um registro da tabela 'trilhas' no SQLite.
 */
public class Trilha {
    private long id;
    private String nome;
    private String dataInicio;
    private String dataFim;
    private long timestampInicio; // Usado para filtrar exclusão por intervalo de datas
    private double velocidadeMedia;
    private double velocidadeMaxima;
    private double distanciaTotal; // Em metros
    private long duracaoMs;        // Em milissegundos

    public Trilha() {
    }

    public Trilha(long id, String nome, String dataInicio, String dataFim, long timestampInicio,
                  double velocidadeMedia, double velocidadeMaxima, double distanciaTotal, long duracaoMs) {
        this.id = id;
        this.nome = nome;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.timestampInicio = timestampInicio;
        this.velocidadeMedia = velocidadeMedia;
        this.velocidadeMaxima = velocidadeMaxima;
        this.distanciaTotal = distanciaTotal;
        this.duracaoMs = duracaoMs;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getDataInicio() { return dataInicio; }
    public void setDataInicio(String dataInicio) { this.dataInicio = dataInicio; }

    public String getDataFim() { return dataFim; }
    public void setDataFim(String dataFim) { this.dataFim = dataFim; }

    public long getTimestampInicio() { return timestampInicio; }
    public void setTimestampInicio(long timestampInicio) { this.timestampInicio = timestampInicio; }

    public double getVelocidadeMedia() { return velocidadeMedia; }
    public void setVelocidadeMedia(double velocidadeMedia) { this.velocidadeMedia = velocidadeMedia; }

    public double getVelocidadeMaxima() { return velocidadeMaxima; }
    public void setVelocidadeMaxima(double velocidadeMaxima) { this.velocidadeMaxima = velocidadeMaxima; }

    public double getDistanciaTotal() { return distanciaTotal; }
    public void setDistanciaTotal(double distanciaTotal) { this.distanciaTotal = distanciaTotal; }

    public long getDuracaoMs() { return duracaoMs; }
    public void setDuracaoMs(long duracaoMs) { this.duracaoMs = duracaoMs; }
}