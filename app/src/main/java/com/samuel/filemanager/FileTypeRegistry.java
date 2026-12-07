package com.samuel.filemanager;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Extension recognition is separate from actual decoding/editing support. */
final class FileTypeRegistry {
    static final class Info {
        final String category;
        final String capability;
        final String mime;
        Info(String category, String capability, String mime) {
            this.category = category; this.capability = capability; this.mime = mime;
        }
    }

    private static final Map<String, Info> TYPES = new HashMap<>();
    static {
        add("Imagem", "visualizador do sistema/preview básico", "application/octet-stream",
            "jpg jpeg jpe png apng gif webp bmp dib tif tiff ico heic heif avif jfif raw cr2 cr3 nef nrw arw srf sr2 dng raf rw2 orf pef x3f psd psb ai eps ps svg svgz tga exr hdr dds ktx ktx2 basis jp2 j2k jpf jpx jpm mj2 pcx ppm pgm pbm pnm pam xbm xpm");
        add("3D e CAD", "reconhecido; requer visualizador especializado", "model/*",
            "obj mtl fbx gltf glb stl dae 3ds blend abc usd usdz usdc usda ply pcd xyz vdb vox step stp iges igs brep dwg dxf dgn ifc rvt rfa skp 3mf amf gcode gco gc gz");
        add("Áudio", "reprodução conforme codec do Android", "audio/*",
            "mp3 wav ogg oga opus flac aac m4a m4b m4p mp4a wma alac aiff aif au snd mid midi kar rmi mod xm it s3m mt2 umx mo3 mp2 ac3 eac3 dts amr awb caf mka ape wv spx sf2 sfz");
        add("Vídeo", "reprodução conforme codec do Android", "video/*",
            "mp4 m4v mkv webm avi mov qt wmv asf flv f4v f4p f4a f4b mpg mpeg m1v m2v mpv m2ts mts ts m2t vob ogv 3gp 3g2 dv yuv rm rmvb viv nut mxf");
        add("Legendas e playlists", "texto/metadata", "text/plain",
            "srt ass ssa vtt sub sbv lrc smi sami idx mpl mpl2 dks pjs txt m3u m3u8 pls xspf cue");
        add("Minecraft e mods", "inspecionar pacote ZIP; não executar código", "application/zip",
            "jar mcpack mcaddon mcworld mcproject mctemplate mcstructure mcfunction mcmeta mcshader mcpakc");
        add("Jogos e ROMs", "reconhecido; não executar nem emular", "application/octet-stream",
            "nes unf fam gb gbc gba agb nds srl 3ds cia cci n64 z64 v64 smc sfc fig swc gen md smd bin iso cso chd cue gdi cdi wbfs wud wux nsp xci psp pbp cso wad dol elf apkx xapk apks");
        add("Windows e sistema", "identificação; não executar", "application/octet-stream",
            "exe dll sys drv ocx scr msi msp mst cab inf reg bat cmd ps1 psd1 psm1 vbs vbe js jse wsf wsh com cpl lnk appx msix appxbundle msixbundle");
        add("Linux, Unix e Android", "identificação; instalação/execução não automática", "application/octet-stream",
            "deb rpm apk aab apks xapk tar gz bz2 xz zst snap flatpak appimage sh bash zsh fish csh ksh so a ar ko img sparseimg odex vdex oat dex art jar war ear aar aab");
        add("Programação e web", "editor de texto básico quando seguro e legível", "text/plain",
            "c h cc cpp cxx hpp hxx cs java kt kts scala groovy go rs py pyw rb php phtml blade.php js jsx ts tsx mjs cjs html htm css scss sass less json jsonc xml xsd xsl xslt yaml yml toml ini cfg conf properties env md markdown rst tex sql db ddl graphql gql proto swift m objc mm dart lua pl pm r jl ex exs erl hr hs lhs fs fsx vb vbs pas pp asm s inc cmake gradle make mk dockerfile gitignore gitattributes editorconfig lock");
        add("Documentos e livros", "texto básico ou abertura com aplicativo compatível", "application/octet-stream",
            "pdf txt rtf doc docx odt ott pages wpd wps xls xlsx xlsm xlsb ods csv tsv ppt pptx pps ppsx odp key epub mobi azw azw3 kfx djvu djv cbz cbr cbt cb7 chm fb2 lit ps epub3");
        add("Dados e ciência", "reconhecido; visualização depende do formato", "application/octet-stream",
            "sqlite sqlite3 db db3 mdb accdb parquet avro orc arrow feather h5 hdf5 nc netcdf fits fit fts mat rds rdata sav dta sas7bdat por pkl pickle npy npz pth pt onnx tflite pb model weights");
        add("Arquivos e backups", "listar/extrair quando o mecanismo suportar", "application/octet-stream",
            "zip 7z tar tgz taz gz gzip bz2 bzip2 xz txz zst zstd lz lz4 lzma lzo br rar cpio ar deb rpm iso img dmg vhd vhdx vmdk vdi qcow qcow2 ova ovf wim esd swm bak backup old tmp");
    }

    private static void add(String category, String capability, String mime, String values) {
        for (String ext : values.split(" ")) {
            if (!ext.isEmpty()) TYPES.put(ext.toLowerCase(Locale.ROOT),
                    new Info(category, capability, mime));
        }
    }

    static Info lookup(String filename) {
        if (filename == null) return null;
        String name = filename.toLowerCase(Locale.ROOT);
        // Longest suffix first supports compound extensions such as .tar.gz and .blade.php.
        String best = null;
        for (String ext : TYPES.keySet()) {
            String suffix = "." + ext;
            if (name.endsWith(suffix) && (best == null || suffix.length() > best.length())) best = suffix;
        }
        return best == null ? null : TYPES.get(best.substring(1));
    }

    static Set<String> extensions() {
        return Collections.unmodifiableSet(new HashSet<>(TYPES.keySet()));
    }

    private FileTypeRegistry() {}
}
