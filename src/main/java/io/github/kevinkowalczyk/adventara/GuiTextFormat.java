package io.github.kevinkowalczyk.adventara;

public final class GuiTextFormat {

    private GuiTextFormat() {

    }

    public static String formatEnumName(String rawName) {
        String[] parts = rawName.split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            sb.append(Character.toUpperCase(part.charAt(0)))
                    .append(part.substring(1).toLowerCase())
                    .append(" ");
        }
        return sb.toString().trim();
    }
}