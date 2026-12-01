package com.jjcompany.a100rumo;

/**
 * Classe modelo que representa um ponto geográfico (latitude e longitude)
 * pertencente a uma trilha na tabela 'pontos_trilha'.
 */
public class PontoTrilha {
    private long id;
    private long trilhaId;
    private double latitude;
    private double longitude;

    public PontoTrilha(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public PontoTrilha(long id, long trilhaId, double latitude, double longitude) {
        this.id = id;
        this.trilhaId = trilhaId;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public long getId() { return id; }
    public long getTrilhaId() { return trilhaId; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
}