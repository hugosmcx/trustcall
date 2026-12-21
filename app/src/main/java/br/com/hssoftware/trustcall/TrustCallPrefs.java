package br.com.hssoftware.trustcall;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class TrustCallPrefs {

    public static final String PREFS_NAME = "TRUST_CALL_PREFS";

    public static final String KEY_BLOQUEIO_ATIVO = "BLOQUEIO_ATIVO";
    public static final String KEY_AUMENTAR_VOLUME_ATIVO = "AUMENTAR_VOLUME_ATIVO";
    public static final String KEY_MODO_AUMENTAR_VOLUME = "MODO_AUMENTAR_VOLUME";
    public static final String KEY_CONTATOS_VOLUME_SELECIONADOS = "CONTATOS_VOLUME_SELECIONADOS";
    public static final String KEY_CONTATOS_VOLUME_EXCETO = "CONTATOS_VOLUME_EXCETO";

    public enum ModoVolume {
        TODOS,
        APENAS_SELECIONADOS,
        EXCETO_SELECIONADOS;

        public static ModoVolume fromString(String value) {
            if (value == null) {
                return TODOS;
            }
            try {
                return ModoVolume.valueOf(value);
            } catch (IllegalArgumentException e) {
                return TODOS;
            }
        }
    }

    private TrustCallPrefs() {
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isServicoAtivo(Context context) {
        return getPrefs(context).getBoolean(KEY_BLOQUEIO_ATIVO, false);
    }

    public static void setServicoAtivo(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_BLOQUEIO_ATIVO, enabled).apply();
    }

    public static boolean isAumentarVolumeAtivo(Context context) {
        return getPrefs(context).getBoolean(KEY_AUMENTAR_VOLUME_ATIVO, false);
    }

    public static void setAumentarVolumeAtivo(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_AUMENTAR_VOLUME_ATIVO, enabled).apply();
    }

    public static ModoVolume getModoAumentarVolume(Context context) {
        String raw = getPrefs(context).getString(KEY_MODO_AUMENTAR_VOLUME, ModoVolume.TODOS.name());
        return ModoVolume.fromString(raw);
    }

    public static void setModoAumentarVolume(Context context, ModoVolume modo) {
        ModoVolume safeModo = modo != null ? modo : ModoVolume.TODOS;
        getPrefs(context).edit().putString(KEY_MODO_AUMENTAR_VOLUME, safeModo.name()).apply();
    }

    public static Set<String> getContatosSelecionados(Context context) {
        return getStringSetCopy(context, KEY_CONTATOS_VOLUME_SELECIONADOS);
    }

    public static void setContatosSelecionados(Context context, Set<String> lookupKeys) {
        saveStringSetCopy(context, KEY_CONTATOS_VOLUME_SELECIONADOS, lookupKeys);
    }

    public static Set<String> getContatosExceto(Context context) {
        return getStringSetCopy(context, KEY_CONTATOS_VOLUME_EXCETO);
    }

    public static void setContatosExceto(Context context, Set<String> lookupKeys) {
        saveStringSetCopy(context, KEY_CONTATOS_VOLUME_EXCETO, lookupKeys);
    }

    public static Set<String> getContatosDoModo(Context context, ModoVolume modo) {
        if (modo == ModoVolume.APENAS_SELECIONADOS) {
            return getContatosSelecionados(context);
        } else if (modo == ModoVolume.EXCETO_SELECIONADOS) {
            return getContatosExceto(context);
        }
        return new HashSet<>();
    }

    public static void setContatosDoModo(Context context, ModoVolume modo, Set<String> lookupKeys) {
        if (modo == ModoVolume.APENAS_SELECIONADOS) {
            setContatosSelecionados(context, lookupKeys);
        } else if (modo == ModoVolume.EXCETO_SELECIONADOS) {
            setContatosExceto(context, lookupKeys);
        }
    }

    public static boolean deveAumentarVolumeParaContato(
            ModoVolume modo,
            String lookupKey,
            Set<String> selecionados,
            Set<String> exceto
    ) {
        if (lookupKey == null || lookupKey.isEmpty()) {
            return false;
        }
        ModoVolume safeModo = modo != null ? modo : ModoVolume.TODOS;
        switch (safeModo) {
            case APENAS_SELECIONADOS:
                return selecionados != null && selecionados.contains(lookupKey);
            case EXCETO_SELECIONADOS:
                return exceto == null || !exceto.contains(lookupKey);
            case TODOS:
            default:
                return true;
        }
    }

    private static Set<String> getStringSetCopy(Context context, String key) {
        Set<String> stored = getPrefs(context).getStringSet(key, Collections.emptySet());
        return stored != null ? new HashSet<>(stored) : new HashSet<>();
    }

    private static void saveStringSetCopy(Context context, String key, Set<String> values) {
        Set<String> copy = values != null ? new HashSet<>(values) : new HashSet<>();
        getPrefs(context).edit().putStringSet(key, copy).apply();
    }
}
