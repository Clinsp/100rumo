package com.jjcompany.a100rumo;

import android.content.SharedPreferences;
import android.location.Location;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Tela de Visualização de Trilha.
 * Desenha no mapa o trajeto salvo no SQLite e apresenta sobrepostas as informações:
 * data/hora de início, velocidade média, velocidade máxima, distância total e duração.
 */
public class VisualizarTrilhaActivity extends AppCompatActivity implements OnMapReadyCallback {

    private TextView tvVisNomeTrilha;
    private TextView tvVisDataInicio;
    private TextView tvVisVelocidades;
    private TextView tvVisDistanciaDuracao;
    private Button btnVoltarVisualizar;

    private BancoHelper bancoHelper;
    private Trilha trilha;
    private List<PontoTrilha> pontos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_visualizar_trilha);

        bancoHelper = new BancoHelper(this);
        inicializarComponentes();

        long trilhaId = getIntent().getLongExtra("TRILHA_ID", -1);
        trilha = bancoHelper.buscarTrilhaPorId(trilhaId);
        pontos = bancoHelper.buscarPontosDaTrilha(trilhaId);

        if (trilha == null) {
            Toast.makeText(this, "Erro ao carregar trilha.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        preencherInformacoesTextuais();

        btnVoltarVisualizar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapVisualizar);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void inicializarComponentes() {
        tvVisNomeTrilha = findViewById(R.id.tvVisNomeTrilha);
        tvVisDataInicio = findViewById(R.id.tvVisDataInicio);
        tvVisVelocidades = findViewById(R.id.tvVisVelocidades);
        tvVisDistanciaDuracao = findViewById(R.id.tvVisDistanciaDuracao);
        btnVoltarVisualizar = findViewById(R.id.btnVoltarVisualizar);
    }

    /**
     * Preenche o cartão sobreposto com os dados estatísticos da trilha selecionada.
     */
    private void preencherInformacoesTextuais() {
        tvVisNomeTrilha.setText(trilha.getNome());
        tvVisDataInicio.setText(getString(R.string.vis_data_inicio_formatado, trilha.getDataInicio()));

        tvVisVelocidades.setText(String.format(Locale.getDefault(),
                "Vel. Média: %.1f km/h  |  Vel. Máxima: %.1f km/h",
                trilha.getVelocidadeMedia(), trilha.getVelocidadeMaxima()));

        String duracaoFormatada = formatarDuracao(trilha.getDuracaoMs());
        tvVisDistanciaDuracao.setText(String.format(Locale.getDefault(),
                "Distância: %.2f km  |  Duração: %s",
                trilha.getDistanciaTotal() / 1000.0, duracaoFormatada));
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        // Respeita o Tipo de Mapa definido na tela de Configurações
        SharedPreferences prefs = getSharedPreferences(ConfiguracaoActivity.PREFS_NAME, MODE_PRIVATE);
        String tipoMapa = prefs.getString(ConfiguracaoActivity.KEY_TIPO_MAPA, ConfiguracaoActivity.MAPA_VETORIAL);

        if (ConfiguracaoActivity.MAPA_SATELITE.equals(tipoMapa)) {
            googleMap.setMapType(GoogleMap.MAP_TYPE_SATELLITE);
        } else {
            googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
        }

        if (pontos == null || pontos.isEmpty()) {
            Toast.makeText(this, "Esta trilha não possui coordenadas gravadas.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<LatLng> coordenadas = new ArrayList<>();
        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();

        for (PontoTrilha p : pontos) {
            LatLng latLng = new LatLng(p.getLatitude(), p.getLongitude());
            coordenadas.add(latLng);
            boundsBuilder.include(latLng);
        }

        // Desenha o trajeto completo no mapa
        googleMap.addPolyline(new PolylineOptions()
                .addAll(coordenadas)
                .width(12f)
                .color(Color.parseColor("#1565C0")));

        // Marca o ponto inicial (verde) e o ponto final (vermelho)
        googleMap.addMarker(new MarkerOptions()
                .position(coordenadas.get(0))
                .title("Início da Trilha")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));

        googleMap.addMarker(new MarkerOptions()
                .position(coordenadas.get(coordenadas.size() - 1))
                .title("Fim da Trilha")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));

        // Enquadra todo o percurso automaticamente na tela
        if (coordenadas.size() == 1) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(coordenadas.get(0), 17f));
        } else {
            LatLngBounds bounds = boundsBuilder.build();
            googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 140));
        }

        // Respeita a forma de navegação definida nas Configurações (Course Up = rumo do percurso)
        String formaNav = prefs.getString(ConfiguracaoActivity.KEY_FORMA_NAVEGACAO,
                ConfiguracaoActivity.NAV_NORTH_UP);
        float rumoCamera = ConfiguracaoActivity.NAV_COURSE_UP.equals(formaNav)
                ? calcularRumoTrilha() : 0f;

        CameraPosition posicaoAtual = googleMap.getCameraPosition();
        googleMap.moveCamera(CameraUpdateFactory.newCameraPosition(
                new CameraPosition.Builder(posicaoAtual).bearing(rumoCamera).build()));
    }

    /**
     * Calcula o rumo entre o primeiro e o último ponto gravado (Location.bearingTo).
     * Usado quando a configuração de navegação é Course Up.
     */
    private float calcularRumoTrilha() {
        if (pontos == null || pontos.size() < 2) {
            return 0f;
        }

        PontoTrilha primeiro = pontos.get(0);
        PontoTrilha ultimo = pontos.get(pontos.size() - 1);

        Location locInicio = new Location("trilha");
        locInicio.setLatitude(primeiro.getLatitude());
        locInicio.setLongitude(primeiro.getLongitude());

        Location locFim = new Location("trilha");
        locFim.setLatitude(ultimo.getLatitude());
        locFim.setLongitude(ultimo.getLongitude());

        return locInicio.bearingTo(locFim);
    }

    /**
     * Converte milissegundos para o formato legível HH:mm:ss.
     */
    private String formatarDuracao(long millis) {
        long horas = TimeUnit.MILLISECONDS.toHours(millis);
        long minutos = TimeUnit.MILLISECONDS.toMinutes(millis) % 60;
        long segundos = TimeUnit.MILLISECONDS.toSeconds(millis) % 60;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", horas, minutos, segundos);
    }
}