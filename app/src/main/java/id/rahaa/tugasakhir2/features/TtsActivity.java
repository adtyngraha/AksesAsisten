package id.rahaa.tugasakhir2.features;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import id.rahaa.tugasakhir2.R;
import id.rahaa.tugasakhir2.base.BaseActivity;
import id.rahaa.tugasakhir2.helper.PreferenceHelper;
import id.rahaa.tugasakhir2.helper.PreferenceHelper.QuickPhraseItem;

public class TtsActivity extends BaseActivity {

    private EditText etInput;
    private RecyclerView rvQuickPhrases;
    private QuickPhrasesAdapter adapter;
    private List<QuickPhraseItem> quickPhrasesList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tts);

        etInput = findViewById(R.id.et_input);
        rvQuickPhrases = findViewById(R.id.rv_quick_phrases);

        // Load kalimat cepat dari SharedPreferences
        quickPhrasesList = prefs.getQuickPhrases();

        // Konfigurasi RecyclerView dengan Grid 2 kolom
        rvQuickPhrases.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new QuickPhrasesAdapter();
        rvQuickPhrases.setAdapter(adapter);

        // Tombol bicara utama dari input EditText
        findViewById(R.id.btn_speak).setOnClickListener(v -> {
            vibrate();
            String text = etInput.getText().toString().trim();
            if (!text.isEmpty()) {
                speakGuide(text);
            } else {
                speakGuide("Kotak tulisan masih kosong. Silakan ketik sesuatu terlebih dahulu.");
            }
        });

        // Tombol tambah kalimat cepat baru
        findViewById(R.id.btn_add_quick).setOnClickListener(v -> {
            vibrate();
            showAddQuickPhraseDialog();
        });
    }

    private void showAddQuickPhraseDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Tambah Kalimat Cepat");

        // Membuat layout dialog dinamis
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 32, 48, 32);

        final EditText etLabel = new EditText(this);
        etLabel.setHint("Label Tombol (cth: Minta Makan)");
        etLabel.setSingleLine(true);
        layout.addView(etLabel);

        final EditText etText = new EditText(this);
        etText.setHint("Kalimat diucapkan (cth: Tolong ambilkan makan)");
        etText.setSingleLine(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = 24;
        etText.setLayoutParams(params);
        layout.addView(etText);

        builder.setView(layout);

        builder.setPositiveButton("Simpan", (dialog, which) -> {
            String label = etLabel.getText().toString().trim();
            String text = etText.getText().toString().trim();

            if (label.isEmpty() || text.isEmpty()) {
                Toast.makeText(TtsActivity.this, "Label dan Kalimat harus diisi!", Toast.LENGTH_SHORT).show();
                speakGuide("Gagal menyimpan, isian tidak lengkap.");
                return;
            }

            // Simpan kalimat baru (kustom) dengan warna ungu default
            QuickPhraseItem newItem = new QuickPhraseItem(text, label, "#7B1FA2", true);
            quickPhrasesList.add(newItem);
            prefs.saveQuickPhrases(quickPhrasesList);

            adapter.notifyItemInserted(quickPhrasesList.size() - 1);
            Toast.makeText(TtsActivity.this, "Berhasil ditambahkan!", Toast.LENGTH_SHORT).show();
            speakGuide("Kalimat cepat " + label + " berhasil ditambahkan.");
        });

        builder.setNegativeButton("Batal", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    @Override
    protected String getGuideText() {
        return getString(R.string.guide_tts);
    }

    // RecyclerView Adapter untuk Kalimat Cepat
    private class QuickPhrasesAdapter extends RecyclerView.Adapter<QuickPhrasesAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_quick_phrase, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            final int pos = holder.getAdapterPosition();
            QuickPhraseItem item = quickPhrasesList.get(pos);
            holder.btnPhrase.setText(item.label);

            // Set warna background dinamis berdasarkan warna item
            try {
                holder.btnPhrase.setBackgroundColor(Color.parseColor(item.colorHex));
            } catch (Exception e) {
                holder.btnPhrase.setBackgroundColor(Color.DKGRAY);
            }

            holder.btnPhrase.setOnClickListener(v -> {
                vibrate();
                speakGuide(item.text);
            });

            // Tampilkan tombol hapus hanya untuk kalimat cepat buatan pengguna (kustom)
            if (item.isCustom) {
                holder.btnDelete.setVisibility(View.VISIBLE);
                holder.btnDelete.setOnClickListener(v -> {
                    vibrate();
                    quickPhrasesList.remove(pos);
                    prefs.saveQuickPhrases(quickPhrasesList);
                    notifyDataSetChanged();
                    Toast.makeText(TtsActivity.this, "Kalimat cepat dihapus", Toast.LENGTH_SHORT).show();
                    speakGuide("Kalimat cepat dihapus.");
                });
            } else {
                holder.btnDelete.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return quickPhrasesList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            Button btnPhrase;
            ImageButton btnDelete;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                btnPhrase = itemView.findViewById(R.id.btn_phrase);
                btnDelete = itemView.findViewById(R.id.btn_delete);
            }
        }
    }
}
