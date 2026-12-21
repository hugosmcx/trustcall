package br.com.hssoftware.trustcall;

import android.Manifest;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Set;

public class MainActivity extends AppCompatActivity {

    Switch switchServico;
    Switch switchAumentarVolume;

    LinearLayout containerConfigVolume;
    Button buttonConfigurarVolume;
    TextView textViewResumoVolume;

    ConstraintLayout constraintLayoutBotoes;

    TextView textViewPermissao;
    Button buttonPermissaoContato;
    TextView textViewConfig;
    Button buttonConfig;

    private static final int CONTACTS_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        switchServico = findViewById(R.id.switchServico);
        switchAumentarVolume = findViewById(R.id.switchAumentarVolume);
        containerConfigVolume = findViewById(R.id.containerConfigVolume);
        buttonConfigurarVolume = findViewById(R.id.buttonConfigurarVolume);
        textViewResumoVolume = findViewById(R.id.textViewResumoVolume);
        constraintLayoutBotoes = findViewById(R.id.constraintLayoutBotoes);

        boolean isServicoAtivo = TrustCallPrefs.isServicoAtivo(this);
        boolean isVolumeAtivo = TrustCallPrefs.isAumentarVolumeAtivo(this);

        switchServico.setChecked(isServicoAtivo);
        switchAumentarVolume.setChecked(isVolumeAtivo);
        mostrarContainer(isServicoAtivo);
        mostrarConfigVolume(isVolumeAtivo);

        switchServico.setOnCheckedChangeListener((compoundButton, b) -> {
            TrustCallPrefs.setServicoAtivo(this, b);
            mostrarContainer(b);
        });

        switchAumentarVolume.setOnCheckedChangeListener((compoundButton, b) -> {
            TrustCallPrefs.setAumentarVolumeAtivo(this, b);
            mostrarConfigVolume(b);
            if (b && !temPermissaoPoliticaNotificacoes()) {
                solicitaPermissaoPoliticaNotificacoes();
            }
        });

        buttonConfigurarVolume.setOnClickListener(view -> {
            startActivity(new Intent(this, VolumeConfigActivity.class));
        });

        textViewPermissao = findViewById(R.id.textViewPermissao);
        buttonPermissaoContato = findViewById(R.id.buttonPermissaoContato);
        buttonPermissaoContato.setOnClickListener(view -> {
            solicitaPermissao();
        });
        textViewConfig = findViewById(R.id.textViewConfig);
        buttonConfig = findViewById(R.id.buttonConfig);
        buttonConfig.setOnClickListener(view -> {
            requestCallScreeningService();
        });

        checkAndRequestContactsPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizarResumoVolume();
        checkAndRequestContactsPermission();
    }

    private void mostrarConfigVolume(boolean mostrar) {
        containerConfigVolume.setVisibility(mostrar ? View.VISIBLE : View.GONE);
        if (mostrar) {
            atualizarResumoVolume();
        }
    }

    private void atualizarResumoVolume() {
        TrustCallPrefs.ModoVolume modo = TrustCallPrefs.getModoAumentarVolume(this);
        if (modo == TrustCallPrefs.ModoVolume.APENAS_SELECIONADOS) {
            Set<String> selecionados = TrustCallPrefs.getContatosSelecionados(this);
            int count = selecionados.size();
            if (count == 0) {
                textViewResumoVolume.setText(R.string.volume_contatos_selecionados_zero);
            } else {
                textViewResumoVolume.setText(getResources().getQuantityString(R.plurals.volume_resumo_apenas, count, count));
            }
        } else if (modo == TrustCallPrefs.ModoVolume.EXCETO_SELECIONADOS) {
            Set<String> exceto = TrustCallPrefs.getContatosExceto(this);
            int count = exceto.size();
            if (count == 0) {
                textViewResumoVolume.setText(R.string.volume_resumo_exceto_zero);
            } else {
                textViewResumoVolume.setText(getResources().getQuantityString(R.plurals.volume_resumo_exceto, count, count));
            }
        } else {
            textViewResumoVolume.setText(R.string.volume_resumo_todos);
        }
    }

    private void requestCallScreeningService() {
        startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
    }

    private void solicitaPermissaoPoliticaNotificacoes() {
        startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
    }

    private boolean temPermissaoPoliticaNotificacoes() {
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        return notificationManager != null && notificationManager.isNotificationPolicyAccessGranted();
    }


    private void checkAndRequestContactsPermission() {
        mostrarBotoes(ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED);
    }

    public void mostrarContainer(boolean mostrar){
        if(mostrar){
            constraintLayoutBotoes.setVisibility(View.VISIBLE);
        }else{
            constraintLayoutBotoes.setVisibility(View.GONE);
        }
    }

    public void mostrarBotoes(boolean mostrar){
        if (mostrar){
            textViewPermissao.setVisibility(View.VISIBLE);
            buttonPermissaoContato.setVisibility(View.VISIBLE);
            textViewConfig.setVisibility(View.GONE);
            buttonConfig.setVisibility(View.GONE);
        }else{
            textViewPermissao.setVisibility(View.GONE);
            buttonPermissaoContato.setVisibility(View.GONE);
            textViewConfig.setVisibility(View.VISIBLE);
            buttonConfig.setVisibility(View.VISIBLE);
        }
    }

    public void solicitaPermissao(){
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS}, CONTACTS_PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) { super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CONTACTS_PERMISSION_REQUEST_CODE) {
            mostrarBotoes(grantResults.length > 0 && grantResults[0] != PackageManager.PERMISSION_GRANTED);
        }
    }

}