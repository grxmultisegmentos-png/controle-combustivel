package br.com.controlecombustivel;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;

public class FormActivity extends Activity {

    public static final String EXTRA_ID = "id";

    private DbHelper db;
    private Abastecimento atual;
    private final Calendar cal = Calendar.getInstance();

    private EditText etData, etKmIni, etKmFim, etLitros, etValor, etObs;
    private AutoCompleteTextView etPlaca;
    private TextView tvCalculo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        db = new DbHelper(this);
        etData = findViewById(R.id.etData);
        etPlaca = findViewById(R.id.etPlaca);
        etKmIni = findViewById(R.id.etKmIni);
        etKmFim = findViewById(R.id.etKmFim);
        etLitros = findViewById(R.id.etLitros);
        etValor = findViewById(R.id.etValor);
        etObs = findViewById(R.id.etObs);
        tvCalculo = findViewById(R.id.tvCalculo);
        Button btnSalvar = findViewById(R.id.btnSalvar);
        Button btnExcluir = findViewById(R.id.btnExcluir);

        etPlaca.setFilters(new InputFilter[]{new InputFilter.AllCaps(), new InputFilter.LengthFilter(8)});
        etPlaca.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, db.placas()));
        etPlaca.setThreshold(1);

        long id = getIntent().getLongExtra(EXTRA_ID, 0);
        if (id != 0) atual = db.buscar(id);

        if (atual != null) {
            setTitle("Editar abastecimento");
            cal.setTimeInMillis(atual.data);
            etPlaca.setText(atual.placa);
            etKmIni.setText(String.valueOf(atual.kmInicial));
            etKmFim.setText(String.valueOf(atual.kmFinal));
            etLitros.setText(Fmt.dec(atual.litros, 2));
            if (atual.valor > 0) etValor.setText(Fmt.dec(atual.valor, 2));
            etObs.setText(atual.obs);
            btnExcluir.setVisibility(View.VISIBLE);
        } else {
            setTitle("Novo abastecimento");
            atual = new Abastecimento();
            btnExcluir.setVisibility(View.GONE);
        }
        etData.setText(Fmt.data(cal.getTimeInMillis()));

        etData.setOnClickListener(v -> new DatePickerDialog(this, (dp, y, m, d) -> {
            cal.set(y, m, d);
            etData.setText(Fmt.data(cal.getTimeInMillis()));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show());

        // Ao digitar uma placa já usada, sugere o km inicial = último km final.
        etPlaca.addTextChangedListener(new Watcher() {
            @Override
            public void afterTextChanged(Editable s) {
                String p = Fmt.normalizarPlaca(s.toString());
                if (Fmt.placaValida(p) && etKmIni.getText().toString().trim().isEmpty()) {
                    long ultimo = db.ultimoKmFinal(p, atual.id);
                    if (ultimo >= 0) {
                        etKmIni.setText(String.valueOf(ultimo));
                        Toast.makeText(FormActivity.this,
                                "Km inicial preenchido com o último km final dessa placa",
                                Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });

        Watcher calc = new Watcher() {
            @Override
            public void afterTextChanged(Editable s) { atualizarCalculo(); }
        };
        etKmIni.addTextChangedListener(calc);
        etKmFim.addTextChangedListener(calc);
        etLitros.addTextChangedListener(calc);
        atualizarCalculo();

        btnSalvar.setOnClickListener(v -> salvar());
        btnExcluir.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Excluir registro?")
                .setMessage("Essa ação não pode ser desfeita.")
                .setPositiveButton("Excluir", (d, w) -> {
                    db.excluir(atual.id);
                    finish();
                })
                .setNegativeButton("Cancelar", null)
                .show());
    }

    private void atualizarCalculo() {
        long ini = Fmt.lerKm(etKmIni.getText().toString());
        long fim = Fmt.lerKm(etKmFim.getText().toString());
        double litros = Fmt.lerDecimal(etLitros.getText().toString());
        if (ini < 0 || fim < 0) {
            tvCalculo.setText("Informe km inicial e final para ver o consumo.");
            return;
        }
        long rodados = fim - ini;
        if (rodados <= 0) {
            tvCalculo.setText("O km final deve ser maior que o km inicial.");
            return;
        }
        String t = "Km rodados: " + Fmt.km(rodados);
        if (!Double.isNaN(litros) && litros > 0) {
            t += "   •   Consumo: " + Fmt.dec(rodados / litros, 2) + " km/l";
        }
        tvCalculo.setText(t);
    }

    private void salvar() {
        String placa = Fmt.normalizarPlaca(etPlaca.getText().toString());
        long ini = Fmt.lerKm(etKmIni.getText().toString());
        long fim = Fmt.lerKm(etKmFim.getText().toString());
        double litros = Fmt.lerDecimal(etLitros.getText().toString());
        String valorTxt = etValor.getText().toString().trim();
        double valor = valorTxt.isEmpty() ? 0 : Fmt.lerDecimal(valorTxt);

        boolean ok = true;
        if (!Fmt.placaValida(placa)) {
            etPlaca.setError("Placa inválida (ex.: ABC1234 ou ABC1D23)");
            ok = false;
        }
        if (ini < 0) {
            etKmIni.setError("Informe o km inicial");
            ok = false;
        }
        if (fim < 0) {
            etKmFim.setError("Informe o km final");
            ok = false;
        } else if (ini >= 0 && fim <= ini) {
            etKmFim.setError("Deve ser maior que o km inicial");
            ok = false;
        }
        if (Double.isNaN(litros) || litros <= 0) {
            etLitros.setError("Informe a quantidade de litros");
            ok = false;
        }
        if (Double.isNaN(valor) || valor < 0) {
            etValor.setError("Valor inválido");
            ok = false;
        }
        if (!ok) return;

        atual.data = cal.getTimeInMillis();
        atual.placa = placa;
        atual.kmInicial = ini;
        atual.kmFinal = fim;
        atual.litros = litros;
        atual.valor = valor;
        atual.obs = etObs.getText().toString().trim();
        db.salvar(atual);
        Toast.makeText(this, "Abastecimento salvo!", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** TextWatcher simplificado. */
    private abstract static class Watcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
    }
}
