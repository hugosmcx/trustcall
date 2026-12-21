package br.com.hssoftware.trustcall;

import android.Manifest;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.telecom.Call;
import android.telecom.CallScreeningService;

import androidx.core.content.ContextCompat;

public class CallFilterService extends CallScreeningService {

    @Override
    public void onScreenCall(Call.Details callDetails) {
        if (!TrustCallPrefs.isServicoAtivo(this)) {
            return;
        }

        String incomingNumber = callDetails.getHandle() != null ? callDetails.getHandle().getSchemeSpecificPart() : null;

        if (!temPermissao() || incomingNumber == null) {
            return;
        }

        String contactLookupKey = ContactsHelper.findContactLookupKey(this, incomingNumber);
        boolean numberInContacts = contactLookupKey != null;

        if (numberInContacts
                && TrustCallPrefs.isAumentarVolumeAtivo(this)
                && temPermissaoPoliticaNotificacoes()
                && deveAumentarVolume(contactLookupKey)) {
            aumentarVolumeDeChamada();
        }

        if (!numberInContacts) {
            CallResponse response = new CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(true)
                    .setSkipNotification(true)
                    .build();

            respondToCall(callDetails, response);
        }
    }

    private boolean deveAumentarVolume(String contactLookupKey) {
        TrustCallPrefs.ModoVolume modo = TrustCallPrefs.getModoAumentarVolume(this);
        return TrustCallPrefs.deveAumentarVolumeParaContato(
                modo,
                contactLookupKey,
                TrustCallPrefs.getContatosSelecionados(this),
                TrustCallPrefs.getContatosExceto(this)
        );
    }

    private void aumentarVolumeDeChamada() {
        AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (audioManager == null) {
            return;
        }

        if (audioManager.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) {
            audioManager.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
        }

        int volumeMaximo = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING);
        audioManager.setStreamVolume(AudioManager.STREAM_RING, volumeMaximo, 0);
    }

    private boolean temPermissao() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean temPermissaoPoliticaNotificacoes() {
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        return notificationManager != null && notificationManager.isNotificationPolicyAccessGranted();
    }
}
