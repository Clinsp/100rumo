package com.jjcompany.a100rumo;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Tela de Configuração do 100rumo.
 * Persiste o Tipo de Mapa (Vetorial ou Satélite) e a Forma de Navegação
 * (North Up ou Course Up) em SharedPreferences para que sejam respeitados
 * nas telas de registro e visualização de trilhas.
 */
public class ConfiguracaoActivity extends AppCompatActivity {

    // Constantes públicas compartilhadas com as demais Activities do sistema
    public static final String PREFS_NAME = "TrilhasPreferencias100Rumo";
    public static final String KEY_TIPO_MAPA = "tipo_mapa";
    public static final String KEY_FORMA_NAVEGACAO = "forma_navegacao";

    public static final String MAPA_VETORIAL = "VETORIAL";
    public static final String MAPA_SATELITE = "SATELITE";

    public static final String NAV_NORTH_UP = "NORTH_UP";
    public static final String NAV_COURSE_UP = "COURSE_UP";

    private RadioGroup rgTipoMapa;
    private RadioButton rbVetorial;
    private RadioButton rbSatelite;

    private RadioGroup rgFormaNavegacao;
    private RadioButton rbNorthUp;
    private RadioButton rbCourseUp;

    private Button btnSalvarConfiguracoes;
    private Button btnVoltar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configuracao);

        inicializarComponentes();
        carregarConfiguracoesSalvas();
        configurarEventos();
    }

    private void inicializarComponentes() {
        rgTipoMapa = findViewById(R.id.rgTipoMapa);
        rbVetorial = findViewById(R.id.rbVetorial);
        rbSatelite = findViewById(R.id.rbSatelite);

        rgFormaNavegacao = findViewById(R.id.rgFormaNavegacao);
        rbNorthUp = findViewById(R.id.rbNorthUp);
        rbCourseUp = findViewById(R.id.rbCourseUp);

        btnSalvarConfiguracoes = findViewById(R.id.btnSalvarConfiguracoes);
        btnVoltar = findViewById(R.id.btnVoltar);
    }

    /**
     * Carrega as preferências atuais ou assume os padrões (Vetorial e North Up).
     */
    private void carregarConfiguracoesSalvas() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String tipoMapaSalvo = prefs.getString(KEY_TIPO_MAPA, MAPA_VETORIAL);
        String formaNavSalva = prefs.getString(KEY_FORMA_NAVEGACAO, NAV_NORTH_UP);

        if (MAPA_SATELITE.equals(tipoMapaSalvo)) {
            rbSatelite.setChecked(true);
        } else {
            rbVetorial.setChecked(true);
        }

        if (NAV_COURSE_UP.equals(formaNavSalva)) {
            rbCourseUp.setChecked(true);
        } else {
            rbNorthUp.setChecked(true);
        }
    }

    private void configurarEventos() {
        btnSalvarConfiguracoes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                salvarConfiguracoes();
            }
        });

        btnVoltar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void salvarConfiguracoes() {
        String tipoMapa = (rgTipoMapa.getCheckedRadioButtonId() == R.id.rbSatelite)
                ? MAPA_SATELITE : MAPA_VETORIAL;

        String formaNav = (rgFormaNavegacao.getCheckedRadioButtonId() == R.id.rbCourseUp)
                ? NAV_COURSE_UP : NAV_NORTH_UP;

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_TIPO_MAPA, tipoMapa);
        editor.putString(KEY_FORMA_NAVEGACAO, formaNav);
        editor.apply();

        Toast.makeText(this, "Configurações salvas!", Toast.LENGTH_SHORT).show();
        finish();
    }
}