package br.com.controlecombustivel;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** Banco de dados local (SQLite) – os dados ficam só no celular. */
public class DbHelper extends SQLiteOpenHelper {

    private static final String DB_NOME = "combustivel.db";
    private static final int DB_VERSAO = 1;
    private static final String T = "abastecimentos";

    public DbHelper(Context ctx) {
        super(ctx, DB_NOME, null, DB_VERSAO);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "data INTEGER NOT NULL, "
                + "placa TEXT NOT NULL, "
                + "km_inicial INTEGER NOT NULL, "
                + "km_final INTEGER NOT NULL, "
                + "litros REAL NOT NULL, "
                + "valor REAL NOT NULL DEFAULT 0, "
                + "obs TEXT)");
        db.execSQL("CREATE INDEX idx_placa ON " + T + "(placa)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        // Sem migrações por enquanto.
    }

    private ContentValues valores(Abastecimento a) {
        ContentValues cv = new ContentValues();
        cv.put("data", a.data);
        cv.put("placa", a.placa);
        cv.put("km_inicial", a.kmInicial);
        cv.put("km_final", a.kmFinal);
        cv.put("litros", a.litros);
        cv.put("valor", a.valor);
        cv.put("obs", a.obs);
        return cv;
    }

    public void salvar(Abastecimento a) {
        SQLiteDatabase db = getWritableDatabase();
        if (a.id == 0) {
            a.id = db.insert(T, null, valores(a));
        } else {
            db.update(T, valores(a), "id = ?", new String[]{String.valueOf(a.id)});
        }
    }

    public void excluir(long id) {
        getWritableDatabase().delete(T, "id = ?", new String[]{String.valueOf(id)});
    }

    private Abastecimento ler(Cursor c) {
        Abastecimento a = new Abastecimento();
        a.id = c.getLong(c.getColumnIndexOrThrow("id"));
        a.data = c.getLong(c.getColumnIndexOrThrow("data"));
        a.placa = c.getString(c.getColumnIndexOrThrow("placa"));
        a.kmInicial = c.getLong(c.getColumnIndexOrThrow("km_inicial"));
        a.kmFinal = c.getLong(c.getColumnIndexOrThrow("km_final"));
        a.litros = c.getDouble(c.getColumnIndexOrThrow("litros"));
        a.valor = c.getDouble(c.getColumnIndexOrThrow("valor"));
        String obs = c.getString(c.getColumnIndexOrThrow("obs"));
        a.obs = obs == null ? "" : obs;
        return a;
    }

    public Abastecimento buscar(long id) {
        try (Cursor c = getReadableDatabase().query(T, null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? ler(c) : null;
        }
    }

    /** Lista os abastecimentos (mais recentes primeiro). placa == null traz todos. */
    public List<Abastecimento> listar(String placa) {
        List<Abastecimento> lista = new ArrayList<>();
        String where = placa == null ? null : "placa = ?";
        String[] args = placa == null ? null : new String[]{placa};
        try (Cursor c = getReadableDatabase().query(T, null, where, args,
                null, null, "data DESC, id DESC")) {
            while (c.moveToNext()) lista.add(ler(c));
        }
        return lista;
    }

    public List<String> placas() {
        List<String> lista = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT DISTINCT placa FROM " + T + " ORDER BY placa", null)) {
            while (c.moveToNext()) lista.add(c.getString(0));
        }
        return lista;
    }

    /** Maior km final já registrado para a placa (ou -1 se não houver). */
    public long ultimoKmFinal(String placa, long ignorarId) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT MAX(km_final) FROM " + T + " WHERE placa = ? AND id <> ?",
                new String[]{placa, String.valueOf(ignorarId)})) {
            if (c.moveToFirst() && !c.isNull(0)) return c.getLong(0);
        }
        return -1;
    }
}
