package com.jjcompany.a100rumo;

import android.Manifest;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Tela de Registro de Trilha em tempo real.
 * - Exibe a posição atual com marcador personalizado e círculo de acurácia.
 * - Respeita as configurações de Tipo de Mapa e Orientação (North Up / Course Up).
 * - Calcula velocidade instantânea, velocidade máxima, distância total e tempo.
 * - Persiste a trilha e seus pontos geográficos no banco SQLite.
 */
public class RegistrarTrilhaActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int CODIGO_PERMISSAO_GPS = 101;

    // Componentes da interface
    private TextView tvVelocidadeAtual;
    private TextView tvVelocidadeMaxima;
    private TextView tvDistanciaTotal;
    private Chronometer cronometroTrilha;
    private Button btnIniciarTrilha;
    private Button btnFinalizarTrilha;

    // Mapa e elementos gráficos sobrepostos
    private GoogleMap mMap;
    private Marker marcadorUsuario;
    private Circle circuloAcuracia;
    private Polyline linhaTrajeto;

    // Serviços de localização
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    // Preferências do usuário
    private String tipoMapaConfig;
    private String formaNavConfig;

    // Variáveis de controle da gravação da trilha
    private boolean gravando = false;
    private long timestampInicio;
    private String dataHoraInicioStr;
    private Location ultimaLocalizacao;
    private double velocidadeMaximaKmh = 0.0;
    private double distanciaTotalMetros = 0.0;
    private final List<PontoTrilha> pontosColetados = new ArrayList<>();
    private final List<LatLng> pontosPolyline = new ArrayList<>();

    private BancoHelper bancoHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrar_trilha);

        bancoHelper = new BancoHelper(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        inicializarComponentes();
        carregarConfiguracoes();
        configurarEventos();

        // Inicializa o mapa de forma assíncrona
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapRegistrar);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void inicializarComponentes() {
        tvVelocidadeAtual = findViewById(R.id.tvVelocidadeAtual);
        tvVelocidadeMaxima = findViewById(R.id.tvVelocidadeMaxima);
        tvDistanciaTotal = findViewById(R.id.tvDistanciaTotal);
        cronometroTrilha = findViewById(R.id.cronometroTrilha);
        btnIniciarTrilha = findViewById(R.id.btnIniciarTrilha);
        btnFinalizarTrilha = findViewById(R.id.btnFinalizarTrilha);
    }

    /**
     * Lê as preferências salvas na ConfiguracaoActivity.
     */
    private void carregarConfiguracoes() {
        SharedPreferences prefs = getSharedPreferences(ConfiguracaoActivity.PREFS_NAME, MODE_PRIVATE);
        tipoMapaConfig = prefs.getString(ConfiguracaoActivity.KEY_TIPO_MAPA, ConfiguracaoActivity.MAPA_VETORIAL);
        formaNavConfig = prefs.getString(ConfiguracaoActivity.KEY_FORMA_NAVEGACAO, ConfiguracaoActivity.NAV_NORTH_UP);
    }

    private void configurarEventos() {
        btnIniciarTrilha.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                iniciarMonitoramentoTrilha();
            }
        });

        btnFinalizarTrilha.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finalizarMonitoramentoTrilha();
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // Aplica o Tipo de Mapa escolhido pelo usuário (Vetorial ou Satélite)
        if (ConfiguracaoActivity.MAPA_SATELITE.equals(tipoMapaConfig)) {
            mMap.setMapType(GoogleMap.MAP_TYPE_SATELLITE);
        } else {
            mMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
        }

        // Habilita a bússola para orientar o mapa (North Up / Course Up)
        mMap.getUiSettings().setCompassEnabled(true);

        verificarPermissaoEIniciarGPS();
    }

    /**
     * Verifica se o usuário concedeu permissão de GPS; caso contrário, solicita em tempo de execução.
     */
    private void verificarPermissaoEIniciarGPS() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, CODIGO_PERMISSAO_GPS);
        } else {
            iniciarAtualizacoesGPS();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CODIGO_PERMISSAO_GPS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                iniciarAtualizacoesGPS();
            } else {
                Toast.makeText(this, "Permissão de GPS necessária para registrar trilhas.", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    /**
     * Configura o recebimento contínuo de coordenadas GPS a cada 2 segundos.
     */
    private void iniciarAtualizacoesGPS() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000)
                .setMinUpdateIntervalMillis(1000)
                .build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                for (Location location : locationResult.getLocations()) {
                    if (location != null) {
                        atualizarPosicaoNoMapa(location);
                    }
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    /**
     * Atualiza o marcador personalizado, o círculo de acurácia, a câmera e os cálculos da trilha.
     */
    private void atualizarPosicaoNoMapa(Location location) {
        if (mMap == null) return;

        LatLng posAtual = new LatLng(location.getLatitude(), location.getLongitude());

        // 1. Atualiza ou cria o marcador personalizado do usuário
        if (marcadorUsuario == null) {
            marcadorUsuario = mMap.addMarker(new MarkerOptions()
                    .position(posAtual)
                    .title("Minha Posição")
                    .anchor(0.5f, 0.5f)
                    .icon(converterDrawableParaBitmap(R.drawable.ic_marcador_usuario)));
        } else {
            marcadorUsuario.setPosition(posAtual);
            if (location.hasBearing()) {
                marcadorUsuario.setRotation(location.getBearing());
            }
        }

        // 2. Atualiza ou cria o círculo semitransparente indicando a acurácia do GPS
        float acuraciaMetros = location.getAccuracy();
        if (circuloAcuracia == null) {
            circuloAcuracia = mMap.addCircle(new CircleOptions()
                    .center(posAtual)
                    .radius(acuraciaMetros)
                    .strokeWidth(2f)
                    .strokeColor(Color.argb(140, 21, 101, 192))
                    .fillColor(Color.argb(50, 30, 136, 229)));
        } else {
            circuloAcuracia.setCenter(posAtual);
            circuloAcuracia.setRadius(acuraciaMetros);
        }

        // 3. Orienta a câmera conforme a configuração (North Up = 0° | Course Up = rumo do deslocamento)
        float rumoCamera = 0f;
        if (ConfiguracaoActivity.NAV_COURSE_UP.equals(formaNavConfig) && location.hasBearing()) {
            rumoCamera = location.getBearing();
        }

        CameraPosition cameraPosition = new CameraPosition.Builder()
                .target(posAtual)
                .zoom(17f)
                .bearing(rumoCamera)
                .build();
        mMap.animateCamera(CameraUpdateFactory.newCameraPosition(cameraPosition));

        // 4. Se a gravação estiver ativa, calcula velocidade, distância e armazena o ponto
        if (gravando) {
            // Calcula velocidade instantânea em km/h (location.getSpeed() retorna m/s)
            double velocidadeAtualKmh = 0.0;
            if (location.hasSpeed()) {
                velocidadeAtualKmh = location.getSpeed() * 3.6;
            } else if (ultimaLocalizacao != null) {
                long deltaTempoMs = location.getTime() - ultimaLocalizacao.getTime();
                if (deltaTempoMs > 0) {
                    float dist = ultimaLocalizacao.distanceTo(location);
                    velocidadeAtualKmh = (dist / (deltaTempoMs / 1000.0)) * 3.6;
                }
            }

            // Atualiza velocidade máxima
            if (velocidadeAtualKmh > velocidadeMaximaKmh) {
                velocidadeMaximaKmh = velocidadeAtualKmh;
            }

            // Soma distância percorrida desde o ponto anterior
            if (ultimaLocalizacao != null) {
                distanciaTotalMetros += ultimaLocalizacao.distanceTo(location);
            }

            // Atualiza textos na interface
            tvVelocidadeAtual.setText(String.format(Locale.getDefault(), "%.1f km/h", velocidadeAtualKmh));
            tvVelocidadeMaxima.setText(String.format(Locale.getDefault(), "%.1f km/h", velocidadeMaximaKmh));
            tvDistanciaTotal.setText(String.format(Locale.getDefault(), "%.2f km", distanciaTotalMetros / 1000.0));

            // Salva o ponto na memória e desenha a linha do percurso no mapa
            pontosColetados.add(new PontoTrilha(location.getLatitude(), location.getLongitude()));
            pontosPolyline.add(posAtual);

            if (linhaTrajeto == null) {
                linhaTrajeto = mMap.addPolyline(new PolylineOptions()
                        .addAll(pontosPolyline)
                        .width(10f)
                        .color(Color.parseColor("#2E7D32")));
            } else {
                linhaTrajeto.setPoints(pontosPolyline);
            }
        }

        ultimaLocalizacao = location;
    }

    /**
     * Inicia o cronômetro e zera os contadores para registrar uma nova trilha.
     */
    private void iniciarMonitoramentoTrilha() {
        gravando = true;
        velocidadeMaximaKmh = 0.0;
        distanciaTotalMetros = 0.0;
        pontosColetados.clear();
        pontosPolyline.clear();

        if (linhaTrajeto != null) {
            linhaTrajeto.remove();
            linhaTrajeto = null;
        }

        timestampInicio = System.currentTimeMillis();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        dataHoraInicioStr = sdf.format(new Date(timestampInicio));

        // Registra o ponto inicial imediatamente caso o GPS já tenha fixado a posição
        if (ultimaLocalizacao != null) {
            pontosColetados.add(new PontoTrilha(ultimaLocalizacao.getLatitude(), ultimaLocalizacao.getLongitude()));
            pontosPolyline.add(new LatLng(ultimaLocalizacao.getLatitude(), ultimaLocalizacao.getLongitude()));
        }

        cronometroTrilha.setBase(SystemClock.elapsedRealtime());
        cronometroTrilha.start();

        btnIniciarTrilha.setEnabled(false);
        btnFinalizarTrilha.setEnabled(true);
        Toast.makeText(this, "Gravação da trilha iniciada!", Toast.LENGTH_SHORT).show();
    }

    /**
     * Para o cronômetro e solicita um nome para salvar a trilha no SQLite.
     */
    private void finalizarMonitoramentoTrilha() {
        gravando = false;
        cronometroTrilha.stop();

        final long duracaoMs = SystemClock.elapsedRealtime() - cronometroTrilha.getBase();
        final String dataHoraFimStr = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
                .format(new Date());

        // Calcula velocidade média: distância (km) / tempo (horas)
        double horas = duracaoMs / 3600000.0;
        final double velocidadeMediaKmh = (horas > 0) ? (distanciaTotalMetros / 1000.0) / horas : 0.0;

        // Diálogo para o usuário digitar o nome da trilha antes de gravar no banco
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Salvar Trilha");
        builder.setMessage("Informe um nome para identificar esta trilha:");

        final EditText inputNome = new EditText(this);
        inputNome.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        inputNome.setHint("Ex: Trilha do Parque Pituaçu");
        builder.setView(inputNome);
        builder.setCancelable(false);

        builder.setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String nomeTrilha = inputNome.getText().toString().trim();
                if (nomeTrilha.isEmpty()) {
                    nomeTrilha = "Trilha " + dataHoraInicioStr;
                }

                Trilha novaTrilha = new Trilha(
                        0,
                        nomeTrilha,
                        dataHoraInicioStr,
                        dataHoraFimStr,
                        timestampInicio,
                        velocidadeMediaKmh,
                        velocidadeMaximaKmh,
                        distanciaTotalMetros,
                        duracaoMs
                );

                bancoHelper.salvarTrilhaCompleta(novaTrilha, pontosColetados);
                Toast.makeText(RegistrarTrilhaActivity.this, "Trilha salva com sucesso!", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        builder.setNegativeButton("Descartar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Toast.makeText(RegistrarTrilhaActivity.this, "Trilha descartada.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        builder.show();
    }

    /**
     * Converte um recurso vetorial XML (Drawable) em BitmapDescriptor compatível com o Google Maps.
     */
    private BitmapDescriptor converterDrawableParaBitmap(int drawableResId) {
        Drawable drawable = ContextCompat.getDrawable(this, drawableResId);
        if (drawable == null) {
            return BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE);
        }
        drawable.setBounds(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        Bitmap bitmap = Bitmap.createBitmap(
                drawable.getIntrinsicWidth(),
                drawable.getIntrinsicHeight(),
                Bitmap.Config.ARGB_8888
        );
        Canvas canvas = new Canvas(bitmap);
        drawable.draw(canvas);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Interrompe atualizações de GPS ao sair da tela para economizar bateria
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }
}