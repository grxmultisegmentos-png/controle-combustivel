package br.com.controlecombustivel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int MENU_EXPORTAR = 1;

    private DbHelper db;
    private Spinner spPlaca;
    private TextView tvRegistros, tvKm, tvLitros, tvMedia, tvTotal, tvVazio;
    private final List<String> placas = new ArrayList<>();
    private List<Abastecimento> itens = new ArrayList<>();
    private ItensAdapter adapter;
    private String filtro = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        db = new DbHelper(this);

        spPlaca = findViewById(R.id.spPlaca);
        tvRegistros = findViewById(R.id.tvRegistros);
        tvKm = findViewById(R.id.tvKm);
        tvLitros = findViewById(R.id.tvLitros);
        tvMedia = findViewById(R.id.tvMedia);
        tvTotal = findViewById(R.id.tvTotal);
        tvVazio = findViewById(R.id.tvVazio);
        ListView lista = findViewById(R.id.lista);
        Button btnNovo = findViewById(R.id.btnNovo);

        adapter = new ItensAdapter();
        lista.setAdapter(adapter);
        lista.setEmptyView(tvVazio);

        btnNovo.setOnClickListener(v -> startActivity(new Intent(this, FormActivity.class)));

        lista.setOnItemClickListener((p, v, pos, id) -> {
            Intent i = new Intent(this, FormActivity.class);
            i.putExtra(FormActivity.EXTRA_ID, itens.get(pos).id);
            startActivity(i);
        });

        lista.setOnItemLongClickListener((p, v, pos, id) -> {
            Abastecimento a = itens.get(pos);
            new AlertDialog.Builder(this)
                    .setTitle("Excluir registro?")
                    .setMessage(a.placa + " – " + Fmt.data(a.data) + "\n"
                            + Fmt.dec(a.litros, 2) + " L\n\nEssa ação não pode ser desfeita.")
                    .setPositiveButton("Excluir", (d, w) -> {
                        db.excluir(a.id);
                        atualizarTudo();
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
            return true;
        });

        spPlaca.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                filtro = pos == 0 ? null : placas.get(pos);
                carregar();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizarTudo();
    }

    private void atualizarTudo() {
        placas.clear();
        placas.add("Todas as placas");
        placas.addAll(db.placas());
        if (filtro != null && !placas.contains(filtro)) filtro = null;

        ArrayAdapter<String> ad = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, placas);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPlaca.setAdapter(ad);
        spPlaca.setSelection(filtro == null ? 0 : placas.indexOf(filtro), false);
        carregar();
    }

    private void carregar() {
        itens = db.listar(filtro);
        adapter.notifyDataSetChanged();

        long km = 0;
        double litros = 0, total = 0;
        for (Abastecimento a : itens) {
            km += a.kmRodados();
            litros += a.litros;
            total += a.valor;
        }
        tvRegistros.setText(String.valueOf(itens.size()));
        tvKm.setText(Fmt.km(km));
        tvLitros.setText(Fmt.dec(litros, 2));
        tvMedia.setText(litros > 0 ? Fmt.dec(km / litros, 2) : "–");
        tvTotal.setText(Fmt.reais(total));
    }

    // ---------- Menu / exportação ----------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, MENU_EXPORTAR, 0, "Exportar CSV")
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_EXPORTAR) {
            exportarCsv();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private String gerarCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("Data;Placa;Km inicial;Km final;Km rodados;Litros;Km/l;Valor (R$);Observacao\n");
        for (Abastecimento a : itens) {
            sb.append(Fmt.data(a.data)).append(';')
                    .append(a.placa).append(';')
                    .append(a.kmInicial).append(';')
                    .append(a.kmFinal).append(';')
                    .append(a.kmRodados()).append(';')
                    .append(Fmt.dec(a.litros, 2)).append(';')
                    .append(Fmt.dec(a.consumo(), 2)).append(';')
                    .append(a.valor > 0 ? Fmt.dec(a.valor, 2) : "").append(';')
                    .append(a.obs.replace(';', ',').replace('\n', ' '))
                    .append('\n');
        }
        return sb.toString();
    }

    private void exportarCsv() {
        if (itens.isEmpty()) {
            Toast.makeText(this, "Nada para exportar.", Toast.LENGTH_SHORT).show();
            return;
        }
        String csv = gerarCsv();
        String nome = "combustivel_"
                + new SimpleDateFormat("yyyyMMdd_HHmm", Locale.ROOT).format(new Date()) + ".csv";

        Intent share = new Intent(Intent.ACTION_SEND);
        share.putExtra(Intent.EXTRA_SUBJECT, "Controle de combustível");

        // Android 10+: salva o arquivo em Downloads e compartilha o arquivo.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, nome);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                        os.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}); // BOM p/ Excel
                        os.write(csv.getBytes(StandardCharsets.UTF_8));
                    }
                    Toast.makeText(this, "Salvo em Downloads/" + nome, Toast.LENGTH_LONG).show();
                    share.setType("text/csv");
                    share.putExtra(Intent.EXTRA_STREAM, uri);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, "Compartilhar planilha"));
                    return;
                }
            } catch (Exception e) {
                // Se falhar, cai no compartilhamento como texto.
            }
        }
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, csv);
        startActivity(Intent.createChooser(share, "Compartilhar dados"));
    }

    // ---------- Lista ----------

    private class ItensAdapter extends BaseAdapter {
        @Override public int getCount() { return itens.size(); }
        @Override public Object getItem(int pos) { return itens.get(pos); }
        @Override public long getItemId(int pos) { return itens.get(pos).id; }

        @Override
        public View getView(int pos, View v, ViewGroup parent) {
            if (v == null) {
                v = LayoutInflater.from(MainActivity.this)
                        .inflate(R.layout.item_abastecimento, parent, false);
            }
            Abastecimento a = itens.get(pos);
            ((TextView) v.findViewById(R.id.tvPlaca)).setText(a.placa);
            ((TextView) v.findViewById(R.id.tvData)).setText(Fmt.data(a.data));
            ((TextView) v.findViewById(R.id.tvKmItem)).setText(
                    "Km " + Fmt.km(a.kmInicial) + " → " + Fmt.km(a.kmFinal)
                            + "  (" + Fmt.km(a.kmRodados()) + " km)");
            String linha = Fmt.dec(a.litros, 2) + " L  •  " + Fmt.dec(a.consumo(), 2) + " km/l";
            if (a.valor > 0) linha += "  •  " + Fmt.reais(a.valor);
            ((TextView) v.findViewById(R.id.tvLitrosItem)).setText(linha);
            TextView tvObs = v.findViewById(R.id.tvObs);
            tvObs.setText(a.obs);
            tvObs.setVisibility(a.obs.isEmpty() ? View.GONE : View.VISIBLE);
            return v;
        }
    }
}
