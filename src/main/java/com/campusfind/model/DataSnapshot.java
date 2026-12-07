package com.campusfind.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Wadah snapshot data yang dipakai untuk menyimpan data aplikasi berbasis berkas. */
public class DataSnapshot implements Serializable {

    private static final long serialVersionUID = 1L;

    private int schemaVersion = 1;
    private int nextItemSeq;
    private Map<Integer, Integer> nextKlaimSeqPerTahun;
    private LinkedHashMap<String, Item> items;
    private LinkedHashMap<String, Klaim> klaim;
    private LinkedHashMap<String, PosPenyimpanan> pos;
    private ArrayList<Notification> notifikasi;
    private LinkedHashMap<String, List<String>> statusLogs;
    private LinkedHashMap<String, String> serahTerima;

    private transient Map<String, String> klaimAktifIndex;

    /** Membuat instance DataSnapshot. */
    public DataSnapshot() {
        this.nextItemSeq = 0;
        this.nextKlaimSeqPerTahun = new HashMap<>();
        this.items = new LinkedHashMap<>();
        this.klaim = new LinkedHashMap<>();
        this.pos = new LinkedHashMap<>();
        this.notifikasi = new ArrayList<>();
        this.statusLogs = new LinkedHashMap<>();
        this.serahTerima = new LinkedHashMap<>();
        this.klaimAktifIndex = new HashMap<>();
    }

    /** Membuat instance SuppressWarnings. */
    @SuppressWarnings("deprecation")
    public void buildIndex() {
        klaimAktifIndex = new HashMap<>();
        for (Map.Entry<String, Klaim> entry : klaim.entrySet()) {
            StatusKlaim status = entry.getValue().getStatus();
            if (status == StatusKlaim.DIAJUKAN
                    || status == StatusKlaim.DISETUJUI) {
                klaimAktifIndex.put(entry.getValue().getItemId(), entry.getKey());
            }
        }
    }

    /** Mengambil schema version. */
    public int getSchemaVersion() {
        return schemaVersion;
    }

    /** Mengatur schema version. */
    public void setSchemaVersion(int schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    /** Mengambil next item seq. */
    public int getNextItemSeq() {
        return nextItemSeq;
    }

    /** Mengatur next item seq. */
    public void setNextItemSeq(int nextItemSeq) {
        this.nextItemSeq = nextItemSeq;
    }

    /** Mengambil next klaim seq per tahun. */
    public Map<Integer, Integer> getNextKlaimSeqPerTahun() {
        return nextKlaimSeqPerTahun;
    }

    /** Mengambil items. */
    public LinkedHashMap<String, Item> getItems() {
        return items;
    }

    /** Mengambil klaim. */
    public LinkedHashMap<String, Klaim> getKlaim() {
        return klaim;
    }

    /** Mengambil pos. */
    public LinkedHashMap<String, PosPenyimpanan> getPos() {
        return pos;
    }

    /** Mengambil notifikasi. */
    public ArrayList<Notification> getNotifikasi() {
        return notifikasi;
    }

    /** Mengambil status logs. */
    public LinkedHashMap<String, List<String>> getStatusLogs() {
        if (statusLogs == null) {
            statusLogs = new LinkedHashMap<>();
        }
        return statusLogs;
    }

    /** Mengambil serah terima. */
    public LinkedHashMap<String, String> getSerahTerima() {
        if (serahTerima == null) {
            serahTerima = new LinkedHashMap<>();
        }
        return serahTerima;
    }

    /** Mengambil klaim aktif index. */
    public Map<String, String> getKlaimAktifIndex() {
        return klaimAktifIndex;
    }
}