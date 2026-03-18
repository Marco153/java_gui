package com.example.java_gui;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class Font {
    private static final String TAG = "Font";

    // Glyph metrics as stored in the BMFont char block
    public static class Glyph {
        public long id;           // character code
        public int x;              // x position in texture atlas
        public int y;              // y position in texture atlas
        public int width;          // glyph width in atlas
        public int height;         // glyph height in atlas
        public short xoffset;      // offset from cursor to glyph's left
        public short yoffset;      // offset from cursor top to glyph's top
        public short xadvance;     // how much to advance cursor after drawing
        public short page;         // texture page index
        public short chnl;         // channel mask (not used for positioning)

        public Glyph() {}
    }

    // Kerning pair
    public static class Kerning {
        public long first;
        public long second;
        public short amount;

        public Kerning(long first, long second, short amount) {
            this.first = first;
            this.second = second;
            this.amount = amount;
        }
    }

    // Font information block
    public static class FontInfo {
        public String face = "";
        public int size;
        public boolean bold;
        public boolean italic;
        public String charset = "";
        public boolean unicode;
        public int stretchH = 100;
        public boolean smooth;
        public int aa = 1;
        public int[] padding = new int[4];  // up, right, down, left
        public int[] spacing = new int[2];   // horizontal, vertical

        public FontInfo() {}
    }

    // Common metrics for the whole font
    public static class Common {
        public int lineHeight;     // full line height
        public int base;           // baseline offset from top of line
        public int scaleW;         // texture atlas width
        public int scaleH;         // texture atlas height
        public int pages;          // number of texture pages
        public boolean packed;     // whether texture is packed
        public int alphaChnl;      // channel meaning
        public int redChnl;
        public int greenChnl;
        public int blueChnl;

        public Common() {}
    }

    // Distance field info (for MSDF)
    public static class DistanceField {
        public String fieldType = "";
        public float distanceRange;

        public DistanceField() {}
    }

    // Rectangle for glyph placement
    public static class Rect {
        public int x, y, width, height;

        public Rect(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }

    // Result of laying out a single glyph
    public static class GlyphPlacement {
        public long id;            // character code
        public Rect srcRect;       // rectangle in atlas (x, y, width, height)
        public int destX;          // screen X position (top-left)
        public int destY;          // screen Y position (top-left)
        public int advance;        // xadvance used for this glyph (after kerning)

        public GlyphPlacement() {}
    }

    private FontInfo info = new FontInfo();
    private Common common = new Common();
    private DistanceField distanceField = new DistanceField();
    private HashMap<Long, Glyph> glyphs = new HashMap<>();
    private HashMap<Long, Short> kernings = new HashMap<>();
    public List<GlyphPlacement> glyph_placs = new ArrayList<>();

    public Font(Context ctx, String path) throws IOException {
        InputStream is = ctx.getAssets().open(path);
        String jsonString = readStream(is);
        loadFromString(jsonString);
    }
    // Read input stream to string
    private String readStream(InputStream is) throws IOException {
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = new BufferedReader(new InputStreamReader(is));
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append("\n");
        }
        reader.close();
        is.close();
        return sb.toString();
    }

    // Load font data from a BMFont JSON string
    public boolean loadFromString(String jsonString) {
        try {
            JSONObject j = new JSONObject(jsonString);

            // Parse info block
            JSONObject jinfo = j.getJSONObject("info");
            Log.i(TAG, "got pages " + jinfo.toString());

            info.face = jinfo.optString("face", "");
            info.size = jinfo.optInt("size", 0);
            info.bold = jinfo.optInt("bold", 0) != 0;
            info.italic = jinfo.optInt("italic", 0) != 0;
            info.unicode = jinfo.optInt("unicode", 0) != 0;
            info.stretchH = jinfo.optInt("stretchH", 100);
            info.smooth = jinfo.optInt("smooth", 0) != 0;
            info.aa = jinfo.optInt("aa", 1);

            Log.i(TAG, "parsed info");

            // Parse padding
            JSONArray pad = jinfo.getJSONArray("padding");
            for (int i = 0; i < 4 && i < pad.length(); i++) {
                info.padding[i] = pad.getInt(i);
            }

            // Parse spacing
            JSONArray sp = jinfo.getJSONArray("spacing");
            for (int i = 0; i < 2 && i < sp.length(); i++) {
                info.spacing[i] = sp.getInt(i);
            }

            Log.i(TAG, "got info");

            // Parse common block
            JSONObject jcommon = j.getJSONObject("common");
            common.lineHeight = jcommon.optInt("lineHeight", 0);
            common.base = jcommon.optInt("base", 0);
            common.scaleW = jcommon.optInt("scaleW", 0);
            common.scaleH = jcommon.optInt("scaleH", 0);
            common.pages = jcommon.optInt("pages", 0);
            common.packed = jcommon.optInt("packed", 0) != 0;
            common.alphaChnl = jcommon.optInt("alphaChnl", 0);
            common.redChnl = jcommon.optInt("redChnl", 0);
            common.greenChnl = jcommon.optInt("greenChnl", 0);
            common.blueChnl = jcommon.optInt("blueChnl", 0);

            Log.i(TAG, "got common");

            // Parse distance field info (if present)
            if (j.has("distanceField")) {
                JSONObject jdf = j.getJSONObject("distanceField");
                distanceField.fieldType = jdf.optString("fieldType", "");
                distanceField.distanceRange = (float) jdf.optDouble("distanceRange", 0.0);
            }

            Log.i(TAG, "got distance field");

            // Parse chars
            glyphs.clear();
            JSONArray jchars = j.getJSONArray("chars");
            for (int i = 0; i < jchars.length(); i++) {
                JSONObject jchar = jchars.getJSONObject(i);
                Glyph g = new Glyph();

                g.id = (long) jchar.optInt("id", 0) & 0xFFFFFFFFL;
                g.x = jchar.optInt("x", 0);
                g.y = jchar.optInt("y", 0);
                g.width = jchar.optInt("width", 0);
                g.height = jchar.optInt("height", 0);
                g.xoffset = (short) jchar.optInt("xoffset", 0);
                g.yoffset = (short) jchar.optInt("yoffset", 0);
                g.xadvance = (short) jchar.optInt("xadvance", 0);
                g.page = (short) jchar.optInt("page", 0);
                g.chnl = (short) jchar.optInt("chnl", 0);

                glyphs.put(g.id, g);
            }

            Log.i(TAG, "got chars: " + glyphs.size());

            // Parse kernings
            kernings.clear();
            if (j.has("kernings")) {
                JSONArray jkernings = j.getJSONArray("kernings");
                for (int i = 0; i < jkernings.length(); i++) {
                    JSONObject jkern = jkernings.getJSONObject(i);
                    long first = (long) jkern.optInt("first", 0) & 0xFFFFFFFFL;
                    long second = (long) jkern.optInt("second", 0) & 0xFFFFFFFFL;
                    short amount = (short) jkern.optInt("amount", 0);

                    long key = (first << 16) | second;
                    kernings.put(key, amount);
                }
            }

            return true;

        } catch (JSONException e) {
            Log.e(TAG, "Error parsing font JSON: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // Get glyph metrics by Unicode code point. Returns null if not found.
    public Glyph getGlyph(long charCode) {
        return glyphs.get(charCode);
    }

    // Get kerning adjustment between two characters. Returns 0 if no kerning.
    public int getKerning(long first, long second) {
        long key = (first << 16) | second;
        Short amount = kernings.get(key);
        return amount != null ? amount : 0;
    }

    // Calculate total width of a string when rendered with this font.
    public int getTextWidth(int[] text) {
        if (text == null || text.length == 0) return 0;

        int width = 0;
        long prev = 0;

        for (int i = 0; i < text.length; i++) {
            long ch = text[i] & 0xFFFFFFFFL;
            Glyph g = getGlyph(ch);
            if (g == null) continue;

            width += g.xadvance;
            if (prev != 0) {
                width += getKerning(prev, ch);
            }
            prev = ch;
        }

        return width;
    }

    // Layout a string: compute positions for each glyph.
    // startX, startY are the top-left corner of the first line.
    // The output list will contain one GlyphPlacement per character.
    public void layoutText(int[] text, int startX, int startY) {
        glyph_placs.clear();
        int cursorX = startX;
        int cursorY = startY;   // top of line
        long prev = 0;

        for (int i = 0; i < text.length; i++) {
            long ch = text[i] & 0xFFFFFFFFL;
            Glyph g = getGlyph(ch);
            if (g == null) {
                prev = 0;
                continue;
            }

            // Apply kerning
            if (prev != 0) {
                cursorX += getKerning(prev, ch);
            }

            // Calculate position
            int destX = cursorX + g.xoffset;
            int destY = cursorY + g.yoffset;

            // Calculate where the baseline is for reference
            int baselineY = cursorY + common.base;
            int glyphBottom = destY + g.height;

            /*
            // Debug first few glyphs
            if (i < 10) {
                Log.i(TAG, String.format("Glyph '%c' (id=%d): yoffset=%d, height=%d",
                        (char)ch, g.id, g.yoffset, g.height));
                Log.i(TAG, String.format("  cursorY=%d, destY=%d, baseline=%d",
                        cursorY, destY, baselineY));
                Log.i(TAG, String.format("  glyph top to baseline: %d", destY - baselineY));
                Log.i(TAG, String.format("  glyph bottom to baseline: %d", glyphBottom - baselineY));
            }
             */

            GlyphPlacement placement = new GlyphPlacement();
            placement.id = ch;
            placement.srcRect = new Rect(g.x, g.y, g.width, g.height);
            placement.destX = destX;
            placement.destY = destY;
            placement.advance = g.xadvance;

            glyph_placs.add(placement);

            // Advance cursor
            cursorX += g.xadvance;
            prev = ch;
        }
    }

    // Accessors
    public FontInfo getInfo() { return info; }
    public Common getCommon() { return common; }
    public DistanceField getDistanceField() { return distanceField; }
}




