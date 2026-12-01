package com.jjcompany.a100rumo;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

/**
 * Classe responsável pela criação e manipulação do banco de dados SQLite '100rumo.db'.
 * Possui duas tabelas relacionadas:
 * 1) trilhas: armazena os dados gerais e estatísticas de cada percurso.
 * 2) pontos_trilha: armazena todas as coordenadas (latitude/longitude) da trilha.
 */
public class BancoHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "100rumo.db";
    private static final int DATABASE_VERSION = 1;

    // Constantes da Tabela 1: trilhas
    public static final String TABELA_TRILHAS = "trilhas";
    public static final String COL_ID = "id";
    public static final String COL_NOME = "nome";
    public static final String COL_DATA_INICIO = "data_inicio";
    public static final String COL_DATA_FIM = "data_fim";
    public static final String COL_TIMESTAMP_INICIO = "timestamp_inicio";
    public static final String COL_VEL_MEDIA = "velocidade_media";
    public static final String COL_VEL_MAXIMA = "velocidade_maxima";
    public static final String COL_DISTANCIA = "distancia_total";
    public static final String COL_DURACAO = "duracao_ms";

    // Constantes da Tabela 2: pontos_trilha
    public static final String TABELA_PONTOS = "pontos_trilha";
    public static final String COL_PONTO_ID = "id";
    public static final String COL_TRILHA_ID = "trilha_id";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";

    public BancoHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Criação da tabela principal de trilhas
        String sqlTrilhas = "CREATE TABLE " + TABELA_TRILHAS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_NOME + " TEXT NOT NULL, " +
                COL_DATA_INICIO + " TEXT NOT NULL, " +
                COL_DATA_FIM + " TEXT NOT NULL, " +
                COL_TIMESTAMP_INICIO + " INTEGER NOT NULL, " +
                COL_VEL_MEDIA + " REAL NOT NULL, " +
                COL_VEL_MAXIMA + " REAL NOT NULL, " +
                COL_DISTANCIA + " REAL NOT NULL, " +
                COL_DURACAO + " INTEGER NOT NULL)";

        // Criação da tabela de coordenadas vinculada à trilha via chave estrangeira
        String sqlPontos = "CREATE TABLE " + TABELA_PONTOS + " (" +
                COL_PONTO_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TRILHA_ID + " INTEGER NOT NULL, " +
                COL_LATITUDE + " REAL NOT NULL, " +
                COL_LONGITUDE + " REAL NOT NULL, " +
                "FOREIGN KEY(" + COL_TRILHA_ID + ") REFERENCES " +
                TABELA_TRILHAS + "(" + COL_ID + "))";

        db.execSQL(sqlTrilhas);
        db.execSQL(sqlPontos);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABELA_PONTOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABELA_TRILHAS);
        onCreate(db);
    }

    /**
     * Salva uma nova trilha e toda a sua lista de pontos em uma única transação atômica.
     */
    public long salvarTrilhaCompleta(Trilha trilha, List<PontoTrilha> pontos) {
        SQLiteDatabase db = this.getWritableDatabase();
        long trilhaId = -1;

        db.beginTransaction();
        try {
            ContentValues valoresTrilha = new ContentValues();
            valoresTrilha.put(COL_NOME, trilha.getNome());
            valoresTrilha.put(COL_DATA_INICIO, trilha.getDataInicio());
            valoresTrilha.put(COL_DATA_FIM, trilha.getDataFim());
            valoresTrilha.put(COL_TIMESTAMP_INICIO, trilha.getTimestampInicio());
            valoresTrilha.put(COL_VEL_MEDIA, trilha.getVelocidadeMedia());
            valoresTrilha.put(COL_VEL_MAXIMA, trilha.getVelocidadeMaxima());
            valoresTrilha.put(COL_DISTANCIA, trilha.getDistanciaTotal());
            valoresTrilha.put(COL_DURACAO, trilha.getDuracaoMs());

            trilhaId = db.insert(TABELA_TRILHAS, null, valoresTrilha);

            if (trilhaId != -1 && pontos != null) {
                for (PontoTrilha ponto : pontos) {
                    ContentValues valoresPonto = new ContentValues();
                    valoresPonto.put(COL_TRILHA_ID, trilhaId);
                    valoresPonto.put(COL_LATITUDE, ponto.getLatitude());
                    valoresPonto.put(COL_LONGITUDE, ponto.getLongitude());
                    db.insert(TABELA_PONTOS, null, valoresPonto);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return trilhaId;
    }

    /**
     * Retorna todas as trilhas cadastradas, ordenadas da mais recente para a mais antiga.
     */
    public List<Trilha> listarTodasTrilhas() {
        List<Trilha> lista = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABELA_TRILHAS, null, null, null, null, null, COL_ID + " DESC");

        if (cursor != null) {
            while (cursor.moveToNext()) {
                Trilha t = new Trilha(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_NOME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_DATA_INICIO)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_DATA_FIM)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_TIMESTAMP_INICIO)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_VEL_MEDIA)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_VEL_MAXIMA)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_DISTANCIA)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_DURACAO))
                );
                lista.add(t);
            }
            cursor.close();
        }
        return lista;
    }

    /**
     * Busca uma trilha específica pelo seu ID.
     */
    public Trilha buscarTrilhaPorId(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABELA_TRILHAS, null, COL_ID + "=?",
                new String[]{String.valueOf(id)}, null, null, null);

        Trilha trilha = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                trilha = new Trilha(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_NOME)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_DATA_INICIO)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COL_DATA_FIM)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_TIMESTAMP_INICIO)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_VEL_MEDIA)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_VEL_MAXIMA)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_DISTANCIA)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_DURACAO))
                );
            }
            cursor.close();
        }
        return trilha;
    }

    /**
     * Retorna todos os pontos geográficos de uma trilha na ordem em que foram gravados.
     */
    public List<PontoTrilha> buscarPontosDaTrilha(long trilhaId) {
        List<PontoTrilha> pontos = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABELA_PONTOS, null, COL_TRILHA_ID + "=?",
                new String[]{String.valueOf(trilhaId)}, null, null, COL_PONTO_ID + " ASC");

        if (cursor != null) {
            while (cursor.moveToNext()) {
                pontos.add(new PontoTrilha(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_PONTO_ID)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COL_TRILHA_ID)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                        cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE))
                ));
            }
            cursor.close();
        }
        return pontos;
    }

    /**
     * Atualiza apenas o nome de uma trilha selecionada.
     */
    public void atualizarNomeTrilha(long id, String novoNome) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues valores = new ContentValues();
        valores.put(COL_NOME, novoNome);
        db.update(TABELA_TRILHAS, valores, COL_ID + "=?", new String[]{String.valueOf(id)});
    }

    /**
     * Exclui uma trilha específica e seus respectivos pontos na tabela filha.
     */
    public void excluirTrilhaPorId(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABELA_PONTOS, COL_TRILHA_ID + "=?", new String[]{String.valueOf(id)});
            db.delete(TABELA_TRILHAS, COL_ID + "=?", new String[]{String.valueOf(id)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Exclui todas as trilhas registradas dentro de um intervalo de timestamps (início e fim).
     */
    public int excluirTrilhasPorIntervalo(long inicioMs, long fimMs) {
        SQLiteDatabase db = this.getWritableDatabase();
        int removidas = 0;
        db.beginTransaction();
        try {
            // Remove primeiro os pontos das trilhas que estão dentro do intervalo
            String subQuery = "SELECT " + COL_ID + " FROM " + TABELA_TRILHAS +
                    " WHERE " + COL_TIMESTAMP_INICIO + " BETWEEN ? AND ?";
            db.execSQL("DELETE FROM " + TABELA_PONTOS + " WHERE " + COL_TRILHA_ID + " IN (" + subQuery + ")",
                    new Object[]{inicioMs, fimMs});

            // Remove as trilhas do intervalo
            removidas = db.delete(TABELA_TRILHAS, COL_TIMESTAMP_INICIO + " BETWEEN ? AND ?",
                    new String[]{String.valueOf(inicioMs), String.valueOf(fimMs)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return removidas;
    }

    /**
     * Apaga todo o histórico de pontos e trilhas do banco de dados.
     */
    public void excluirTodasTrilhas() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABELA_PONTOS, null, null);
            db.delete(TABELA_TRILHAS, null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}