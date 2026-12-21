package br.com.hssoftware.trustcall;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VolumeConfigActivity extends AppCompatActivity {

    private static final int CONTACTS_PERMISSION_REQUEST_CODE = 200;

    private RadioGroup radioGroupModoVolume;
    private RadioButton radioTodos;
    private RadioButton radioApenasSelecionados;
    private RadioButton radioExceto;

    private LinearLayout layoutSelecaoContatos;
    private LinearLayout layoutPermissaoContatos;
    private LinearLayout layoutListaContatos;

    private Button buttonConcederPermissao;
    private TextView textViewContagem;
    private Button buttonLimparSelecao;
    private TextView textViewAvisoListaVazia;
    private TextInputEditText editTextBuscarContato;
    private ProgressBar progressBarContatos;
    private TextView textViewEstadoVazio;
    private RecyclerView recyclerViewContatos;

    private ContactsSelectionAdapter adapter;
    private TrustCallPrefs.ModoVolume modoAtual;
    private boolean contactsLoaded = false;
    private boolean isLoadingContacts = false;
    private ExecutorService executorService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_volume_config);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.volumeConfigRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        executorService = Executors.newSingleThreadExecutor();

        MaterialToolbar toolbar = findViewById(R.id.toolbarVolumeConfig);
        toolbar.setNavigationOnClickListener(v -> finish());

        radioGroupModoVolume = findViewById(R.id.radioGroupModoVolume);
        radioTodos = findViewById(R.id.radioTodos);
        radioApenasSelecionados = findViewById(R.id.radioApenasSelecionados);
        radioExceto = findViewById(R.id.radioExceto);

        layoutSelecaoContatos = findViewById(R.id.layoutSelecaoContatos);
        layoutPermissaoContatos = findViewById(R.id.layoutPermissaoContatos);
        layoutListaContatos = findViewById(R.id.layoutListaContatos);

        buttonConcederPermissao = findViewById(R.id.buttonConcederPermissaoContatos);
        textViewContagem = findViewById(R.id.textViewContagemSelecionados);
        buttonLimparSelecao = findViewById(R.id.buttonLimparSelecao);
        textViewAvisoListaVazia = findViewById(R.id.textViewAvisoListaVazia);
        editTextBuscarContato = findViewById(R.id.editTextBuscarContato);
        progressBarContatos = findViewById(R.id.progressBarContatos);
        textViewEstadoVazio = findViewById(R.id.textViewEstadoVazio);
        recyclerViewContatos = findViewById(R.id.recyclerViewContatos);

        adapter = new ContactsSelectionAdapter(selectedKeys -> {
            TrustCallPrefs.setContatosDoModo(this, modoAtual, selectedKeys);
            atualizarResumoSelecao(selectedKeys.size());
        });
        recyclerViewContatos.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewContatos.setAdapter(adapter);

        modoAtual = TrustCallPrefs.getModoAumentarVolume(this);
        marcarRadioInicial(modoAtual);

        radioGroupModoVolume.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioApenasSelecionados) {
                modoAtual = TrustCallPrefs.ModoVolume.APENAS_SELECIONADOS;
            } else if (checkedId == R.id.radioExceto) {
                modoAtual = TrustCallPrefs.ModoVolume.EXCETO_SELECIONADOS;
            } else {
                modoAtual = TrustCallPrefs.ModoVolume.TODOS;
            }
            TrustCallPrefs.setModoAumentarVolume(this, modoAtual);
            atualizarUiPorModo();
        });

        buttonConcederPermissao.setOnClickListener(v ->
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.READ_CONTACTS},
                        CONTACTS_PERMISSION_REQUEST_CODE
                )
        );

        buttonLimparSelecao.setOnClickListener(v -> {
            Set<String> empty = new HashSet<>();
            TrustCallPrefs.setContatosDoModo(this, modoAtual, empty);
            adapter.setSelectedKeys(empty);
            atualizarResumoSelecao(0);
        });

        editTextBuscarContato.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s != null ? s.toString() : "");
                atualizarEstadoVazioLista();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        atualizarUiPorModo();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (modoAtual != TrustCallPrefs.ModoVolume.TODOS && temPermissaoContatos() && !contactsLoaded && !isLoadingContacts) {
            atualizarUiPorModo();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdownNow();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CONTACTS_PERMISSION_REQUEST_CODE) {
            atualizarUiPorModo();
        }
    }

    private void marcarRadioInicial(TrustCallPrefs.ModoVolume modo) {
        if (modo == TrustCallPrefs.ModoVolume.APENAS_SELECIONADOS) {
            radioApenasSelecionados.setChecked(true);
        } else if (modo == TrustCallPrefs.ModoVolume.EXCETO_SELECIONADOS) {
            radioExceto.setChecked(true);
        } else {
            radioTodos.setChecked(true);
        }
    }

    private void atualizarUiPorModo() {
        if (modoAtual == TrustCallPrefs.ModoVolume.TODOS) {
            layoutSelecaoContatos.setVisibility(View.GONE);
            return;
        }

        layoutSelecaoContatos.setVisibility(View.VISIBLE);

        if (!temPermissaoContatos()) {
            layoutPermissaoContatos.setVisibility(View.VISIBLE);
            layoutListaContatos.setVisibility(View.GONE);
            return;
        }

        layoutPermissaoContatos.setVisibility(View.GONE);
        layoutListaContatos.setVisibility(View.VISIBLE);

        Set<String> selectedForMode = TrustCallPrefs.getContatosDoModo(this, modoAtual);
        adapter.setSelectedKeys(selectedForMode);
        atualizarResumoSelecao(selectedForMode.size());

        if (!contactsLoaded && !isLoadingContacts) {
            carregarContatos();
        } else {
            atualizarEstadoVazioLista();
        }
    }

    private void atualizarResumoSelecao(int count) {
        if (modoAtual == TrustCallPrefs.ModoVolume.EXCETO_SELECIONADOS) {
            if (count == 0) {
                textViewContagem.setText(R.string.volume_contatos_excluidos_zero);
            } else {
                textViewContagem.setText(getResources().getQuantityString(R.plurals.volume_contatos_excluidos, count, count));
            }
        } else {
            if (count == 0) {
                textViewContagem.setText(R.string.volume_contatos_selecionados_zero);
            } else {
                textViewContagem.setText(getResources().getQuantityString(R.plurals.volume_contatos_selecionados, count, count));
            }
        }

        buttonLimparSelecao.setVisibility(count > 0 ? View.VISIBLE : View.GONE);

        boolean mostrarAviso = modoAtual == TrustCallPrefs.ModoVolume.APENAS_SELECIONADOS && count == 0;
        textViewAvisoListaVazia.setVisibility(mostrarAviso ? View.VISIBLE : View.GONE);
    }

    private void carregarContatos() {
        isLoadingContacts = true;
        progressBarContatos.setVisibility(View.VISIBLE);
        textViewEstadoVazio.setVisibility(View.GONE);
        recyclerViewContatos.setVisibility(View.GONE);

        executorService.execute(() -> {
            List<ContactItem> loaded = ContactsHelper.loadContactsWithPhone(getApplicationContext());
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                isLoadingContacts = false;
                contactsLoaded = true;
                progressBarContatos.setVisibility(View.GONE);

                adapter.setContacts(loaded);
                Editable currentQuery = editTextBuscarContato.getText();
                if (currentQuery != null && currentQuery.length() > 0) {
                    adapter.filter(currentQuery.toString());
                }
                atualizarEstadoVazioLista();
            });
        });
    }

    private void atualizarEstadoVazioLista() {
        if (isLoadingContacts || !contactsLoaded) {
            return;
        }
        if (adapter.getTotalCount() == 0) {
            textViewEstadoVazio.setText(R.string.volume_sem_contatos);
            textViewEstadoVazio.setVisibility(View.VISIBLE);
            recyclerViewContatos.setVisibility(View.GONE);
        } else if (adapter.getFilteredCount() == 0) {
            textViewEstadoVazio.setText(R.string.volume_busca_sem_resultados);
            textViewEstadoVazio.setVisibility(View.VISIBLE);
            recyclerViewContatos.setVisibility(View.GONE);
        } else {
            textViewEstadoVazio.setVisibility(View.GONE);
            recyclerViewContatos.setVisibility(View.VISIBLE);
        }
    }

    private boolean temPermissaoContatos() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED;
    }
}
