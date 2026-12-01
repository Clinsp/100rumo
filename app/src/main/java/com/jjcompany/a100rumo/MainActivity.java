package com.jjcompany.a100rumo;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Tela Principal do aplicativo 100rumo.
 * Exibe a identidade visual do app e dá acesso às três funcionalidades:
 * Registrar Trilha, Consultar Trilhas e Configurações.
 */
public class MainActivity extends AppCompatActivity {

    private Button btnRegistrarTrilha;
    private Button btnConsultarTrilhas;
    private Button btnConfiguracoes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inicializarComponentes();
        configurarEventos();
    }

    /**
     * Associa os componentes visuais do XML aos atributos Java.
     */
    private void inicializarComponentes() {
        btnRegistrarTrilha = findViewById(R.id.btnRegistrarTrilha);
        btnConsultarTrilhas = findViewById(R.id.btnConsultarTrilhas);
        btnConfiguracoes = findViewById(R.id.btnConfiguracoes);
    }

    /**
     * Configura a navegação via Intents explícitas para cada tela do sistema.
     */
    private void configurarEventos() {
        btnRegistrarTrilha.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, RegistrarTrilhaActivity.class));
            }
        });

        btnConsultarTrilhas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ConsultarTrilhasActivity.class));
            }
        });

        btnConfiguracoes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ConfiguracaoActivity.class));
            }
        });
    }
}