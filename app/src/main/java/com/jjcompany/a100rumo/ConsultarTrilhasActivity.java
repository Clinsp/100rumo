package com.jjcompany.a100rumo;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Tela de Consulta e Gerenciamento de Trilhas.
 * Permite:
 * - Listar todas as trilhas salvas no SQLite;
 * - Consultar o percurso no mapa (VisualizarTrilhaActivity);
 * - Editar o nome de uma trilha selecionada;
 * - Apagar uma trilha específica, trilhas em um intervalo de datas ou todas as trilhas.
 */
public class ConsultarTrilhasActivity extends AppCompatActivity {

    private ListView lvTrilhas;
    private TextView tvListaVazia;
    private Button btnApagarIntervalo;
    private Button btnApagarTodas;
    private Button btnVoltarConsulta;

    private BancoHelper bancoHelper;
    private List<Trilha> listaTrilhas = new ArrayList<>();
    private TrilhaAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_consultar_trilhas);

        bancoHelper = new BancoHelper(this);
        inicializarComponentes();
        configurarEventos();
        carregarListaTrilhas();
    }

    private void inicializarComponentes() {
        lvTrilhas = findViewById(R.id.lvTrilhas);
        tvListaVazia = findViewById(R.id.tvListaVazia);
        btnApagarIntervalo = findViewById(R.id.btnApagarIntervalo);
        btnApagarTodas = findViewById(R.id.btnApagarTodas);
        btnVoltarConsulta = findViewById(R.id.btnVoltarConsulta);

        adapter = new TrilhaAdapter();
        lvTrilhas.setAdapter(adapter);
    }

    /**
     * Atualiza a ListView com os dados atuais do banco SQLite.
     */
    private void carregarListaTrilhas() {
        listaTrilhas = bancoHelper.listarTodasTrilhas();
        adapter.notifyDataSetChanged();

        if (listaTrilhas.isEmpty()) {
            tvListaVazia.setVisibility(View.VISIBLE);
            lvTrilhas.setVisibility(View.GONE);
        } else {
            tvListaVazia.setVisibility(View.GONE);
            lvTrilhas.setVisibility(View.VISIBLE);
        }
    }

    private void configurarEventos() {
        // Ao clicar em uma trilha, exibe menu com as ações: Consultar, Editar ou Apagar
        lvTrilhas.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Trilha trilhaSelecionada = listaTrilhas.get(position);
                exibirOpcoesTrilha(trilhaSelecionada);
            }
        });

        // Exclusão por intervalo de datas usando dois seletores de calendário
        btnApagarIntervalo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listaTrilhas.isEmpty()) {
                    Toast.makeText(ConsultarTrilhasActivity.this, "Não há trilhas para apagar.", Toast.LENGTH_SHORT).show();
                    return;
                }
                selecionarIntervaloParaExcluir();
            }
        });

        // Exclusão de todas as trilhas com confirmação
        btnApagarTodas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listaTrilhas.isEmpty()) {
                    Toast.makeText(ConsultarTrilhasActivity.this, "Não há trilhas para apagar.", Toast.LENGTH_SHORT).show();
                    return;
                }
                confirmarExclusaoTodas();
            }
        });

        btnVoltarConsulta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    /**
     * Exibe um diálogo com as 3 operações exigidas para uma trilha individual.
     */
    private void exibirOpcoesTrilha(final Trilha trilha) {
        String[] opcoes = {"Consultar no Mapa", "Editar Nome", "Apagar esta Trilha"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(trilha.getNome());
        builder.setItems(opcoes, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (which == 0) {
                    // Abre a tela de visualização do percurso no mapa
                    Intent intent = new Intent(ConsultarTrilhasActivity.this, VisualizarTrilhaActivity.class);
                    intent.putExtra("TRILHA_ID", trilha.getId());
                    startActivity(intent);
                } else if (which == 1) {
                    // Permite alterar o nome da trilha
                    editarNomeTrilha(trilha);
                } else if (which == 2) {
                    // Exclui apenas esta trilha específica
                    confirmarExclusaoUnica(trilha);
                }
            }
        });
        builder.show();
    }

    /**
     * Abre um diálogo para edição do nome da trilha selecionada.
     */
    private void editarNomeTrilha(final Trilha trilha) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Editar Nome da Trilha");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setText(trilha.getNome());
        builder.setView(input);

        builder.setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String novoNome = input.getText().toString().trim();
                if (!novoNome.isEmpty()) {
                    bancoHelper.atualizarNomeTrilha(trilha.getId(), novoNome);
                    carregarListaTrilhas();
                    Toast.makeText(ConsultarTrilhasActivity.this, "Nome atualizado!", Toast.LENGTH_SHORT).show();
                }
            }
        });
        builder.setNegativeButton("Cancelar", null);
        builder.show();
    }

    private void confirmarExclusaoUnica(final Trilha trilha) {
        new AlertDialog.Builder(this)
                .setTitle("Apagar Trilha")
                .setMessage("Deseja realmente apagar \"" + trilha.getNome() + "\"?")
                .setPositiveButton("Apagar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        bancoHelper.excluirTrilhaPorId(trilha.getId());
                        carregarListaTrilhas();
                        Toast.makeText(ConsultarTrilhasActivity.this, "Trilha apagada.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /**
     * Solicita a Data Inicial e em seguida a Data Final para apagar trilhas no período.
     */
    private void selecionarIntervaloParaExcluir() {
        final Calendar calHoje = Calendar.getInstance();

        DatePickerDialog pickerInicio = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int anoIni, int mesIni, int diaIni) {
                final Calendar calInicio = Calendar.getInstance();
                calInicio.set(anoIni, mesIni, diaIni, 0, 0, 0);
                calInicio.set(Calendar.MILLISECOND, 0);

                // Após escolher a data inicial, abre o seletor da data final
                DatePickerDialog pickerFim = new DatePickerDialog(ConsultarTrilhasActivity.this,
                        new DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(DatePicker view2, int anoFim, int mesFim, int diaFim) {
                                Calendar calFim = Calendar.getInstance();
                                calFim.set(anoFim, mesFim, diaFim, 23, 59, 59);
                                calFim.set(Calendar.MILLISECOND, 999);

                                int qtd = bancoHelper.excluirTrilhasPorIntervalo(
                                        calInicio.getTimeInMillis(), calFim.getTimeInMillis());
                                carregarListaTrilhas();
                                Toast.makeText(ConsultarTrilhasActivity.this,
                                        qtd + " trilha(s) apagada(s) no intervalo.", Toast.LENGTH_SHORT).show();
                            }
                        }, calHoje.get(Calendar.YEAR), calHoje.get(Calendar.MONTH), calHoje.get(Calendar.DAY_OF_MONTH));
                pickerFim.setTitle("Selecione a Data Final");
                pickerFim.show();
            }
        }, calHoje.get(Calendar.YEAR), calHoje.get(Calendar.MONTH), calHoje.get(Calendar.DAY_OF_MONTH));

        pickerInicio.setTitle("Selecione a Data Inicial");
        pickerInicio.show();
    }

    private void confirmarExclusaoTodas() {
        new AlertDialog.Builder(this)
                .setTitle("Apagar Todas as Trilhas")
                .setMessage("Tem certeza que deseja excluir todo o histórico de trilhas?")
                .setPositiveButton("Apagar Tudo", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        bancoHelper.excluirTodasTrilhas();
                        carregarListaTrilhas();
                        Toast.makeText(ConsultarTrilhasActivity.this, "Todas as trilhas foram apagadas.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    /**
     * Adapter interno responsável por preencher cada item da ListView com os dados da trilha.
     */
    private class TrilhaAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return listaTrilhas.size();
        }

        @Override
        public Object getItem(int position) {
            return listaTrilhas.get(position);
        }

        @Override
        public long getItemId(int position) {
            return listaTrilhas.get(position).getId();
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(ConsultarTrilhasActivity.this)
                        .inflate(R.layout.item_trilha, parent, false);
            }

            Trilha t = listaTrilhas.get(position);

            TextView tvNome = convertView.findViewById(R.id.tvItemNomeTrilha);
            TextView tvData = convertView.findViewById(R.id.tvItemDataTrilha);
            TextView tvResumo = convertView.findViewById(R.id.tvItemResumoTrilha);

            tvNome.setText(t.getNome());
            tvData.setText(getString(R.string.item_data_inicio_formatado, t.getDataInicio()));
            tvResumo.setText(String.format(Locale.getDefault(),
                    "Distância: %.2f km  |  Vel. Máx: %.1f km/h",
                    t.getDistanciaTotal() / 1000.0, t.getVelocidadeMaxima()));

            return convertView;
        }
    }
}