package br.com.hssoftware.trustcall;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TrustCallPrefsTest {

    @Test
    public void modoFromString_returnsTodosForNullOrUnknown() {
        assertEquals(TrustCallPrefs.ModoVolume.TODOS, TrustCallPrefs.ModoVolume.fromString(null));
        assertEquals(TrustCallPrefs.ModoVolume.TODOS, TrustCallPrefs.ModoVolume.fromString("INVALIDO"));
        assertEquals(TrustCallPrefs.ModoVolume.APENAS_SELECIONADOS,
                TrustCallPrefs.ModoVolume.fromString("APENAS_SELECIONADOS"));
        assertEquals(TrustCallPrefs.ModoVolume.EXCETO_SELECIONADOS,
                TrustCallPrefs.ModoVolume.fromString("EXCETO_SELECIONADOS"));
    }

    @Test
    public void deveAumentarVolume_modoTodos_aumentaParaQualquerContatoValido() {
        Set<String> selecionados = Collections.emptySet();
        Set<String> exceto = Collections.singleton("k1");

        assertTrue(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.TODOS, "k1", selecionados, exceto));
        assertTrue(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.TODOS, "k2", selecionados, exceto));
    }

    @Test
    public void deveAumentarVolume_modoApenasSelecionados() {
        Set<String> selecionados = new HashSet<>(Arrays.asList("k1", "k2"));
        Set<String> exceto = Collections.singleton("k1");

        assertTrue(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.APENAS_SELECIONADOS, "k1", selecionados, exceto));
        assertFalse(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.APENAS_SELECIONADOS, "k3", selecionados, exceto));
        assertFalse(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.APENAS_SELECIONADOS, "k1", Collections.emptySet(), exceto));
    }

    @Test
    public void deveAumentarVolume_modoExcetoSelecionados() {
        Set<String> selecionados = Collections.singleton("k1");
        Set<String> exceto = new HashSet<>(Arrays.asList("k2", "k3"));

        assertTrue(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.EXCETO_SELECIONADOS, "k1", selecionados, exceto));
        assertFalse(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.EXCETO_SELECIONADOS, "k2", selecionados, exceto));
        assertTrue(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.EXCETO_SELECIONADOS, "k2", selecionados, Collections.emptySet()));
    }

    @Test
    public void deveAumentarVolume_lookupKeyNuloOuVazio_retornaFalse() {
        assertFalse(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.TODOS, null, Collections.emptySet(), Collections.emptySet()));
        assertFalse(TrustCallPrefs.deveAumentarVolumeParaContato(
                TrustCallPrefs.ModoVolume.TODOS, "", Collections.emptySet(), Collections.emptySet()));
    }

    @Test
    public void deveAumentarVolume_modoNulo_assumeTodos() {
        assertTrue(TrustCallPrefs.deveAumentarVolumeParaContato(
                null, "k1", Collections.emptySet(), Collections.emptySet()));
    }
}
