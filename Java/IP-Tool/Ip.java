package ip;


import java.util.Scanner;

/**
 * IP-Tool
 * - akzeptiert Eingaben wie "192.168.1.10" oder "192.168.1.10/24"
 * - akzeptiert Netzmaske als Präfix (z.B. 24) oder als Punktnotation (z.B. 255.255.255.0)
 * - wandelt die Dezimaldarestellung der IP-Adresse in Binärdarstellung um und gibt die Netzmaske, Netzwerkadresse, Broadcast,
 *   erste und letzte Hostadresse sowie Anzahl nutzbarer Hosts aus.
 */
public class Ip {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.print("IP-Adresse eingeben (z.B. 192.168.1.10 oder 192.168.1.10/24): ");
        String line = scanner.nextLine().trim();

        String ipString;
        Integer prefix = null;

        // Falls die IP bereits mit /präfix angegeben wurde
        if (line.contains("/")) {
            String[] parts = line.split("/");
            ipString = parts[0].trim();
            prefix = Integer.parseInt(parts[1].trim());
        } else {
            ipString = line;
        }

        // Falls Präfix noch nicht vorhanden: nachfragen (erlaubt: 24 oder 255.255.255.0)
        if (prefix == null) {
            System.out.print("Netzmaske eingeben (z.B. 24 oder 255.255.255.0): ");
            String maskInput = scanner.nextLine().trim();
            if (maskInput.contains(".")) {
                long mask = parseIpToLong(maskInput);
                prefix = Long.bitCount(mask);
            } else {
                if (maskInput.startsWith("/")) maskInput = maskInput.substring(1);
                prefix = Integer.parseInt(maskInput);
            }
        }

        // Validierung Präfix
        if (prefix < 0 || prefix > 32) {
            System.err.println("Fehler: Präfix muss zwischen 0 und 32 liegen.");
            return;
        }

        long ip = parseIpToLong(ipString);
        long mask = prefixToMask(prefix);
        long network = ip & mask;
        long broadcast = network | (~mask & 0xFFFFFFFFL);

        // Anzahl nutzbarer Hosts
        long usableHosts;
        if (prefix == 32) usableHosts = 1;
        else if (prefix == 31) usableHosts = 2; // RFC 3021, punkt-zu-punkt
        else usableHosts = (1L << (32 - prefix)) - 2;

        // Erste / letzte Hostadresse (falls vorhanden)
        Long firstHost = null;
        Long lastHost = null;
        if (prefix <= 30) {
            firstHost = (network + 1) & 0xFFFFFFFFL;
            lastHost = (broadcast - 1) & 0xFFFFFFFFL;
        } else if (prefix == 31) {
            firstHost = network & 0xFFFFFFFFL;
            lastHost = broadcast & 0xFFFFFFFFL;
        } else { // /32
            firstHost = ip & 0xFFFFFFFFL;
            lastHost = ip & 0xFFFFFFFFL;
        }

        // Ausgabe
        System.out.println();
        System.out.printf("IP:\t\t%s\t%s%n", dotted(ip), binary(ip));
        System.out.printf("Netzmaske:\t%s\t/%d\t%s%n", dotted(mask), prefix, binary(mask));
        System.out.printf("Netzwerk:\t%s\t%s%n", dotted(network), binary(network));
        System.out.printf("Broadcast:\t%s\t%s%n", dotted(broadcast), binary(broadcast));

        if (prefix <= 30) {
            System.out.printf("Erster Host:\t%s\t%s%n", dotted(firstHost), binary(firstHost));
            System.out.printf("Letzter Host:\t%s\t%s%n", dotted(lastHost), binary(lastHost));
            System.out.printf("Nutzbare Hosts:\t%d%n", usableHosts);
        } else if (prefix == 31) {
            System.out.println("Präfix /31: zwei Adressen, geeignet für Punkt-zu-Punkt-Verbindungen.");
            System.out.printf("Host-Adressen:\t%s, %s%n", dotted(firstHost), dotted(lastHost));
        } else { // /32
            System.out.println("Präfix /32: Einzeladresse (Host und Netzwerk sind identisch).");
            System.out.printf("Adresse:\t%s%n", dotted(firstHost));
        }

        scanner.close();
    }

    // Hilfsfunktionen
    private static long parseIpToLong(String s) {
        String[] parts = s.split("\\.");
        if (parts.length != 4) throw new IllegalArgumentException("Ungültige IP: " + s);
        long val = 0;
        for (String p : parts) {
            int oct = Integer.parseInt(p.trim());
            if (oct < 0 || oct > 255) throw new IllegalArgumentException("IP-Byte außerhalb des Bereichs 0-255: " + oct);
            val = (val << 8) | (oct & 0xFF);
        }
        return val & 0xFFFFFFFFL;
    }

    private static long prefixToMask(int prefix) {
        if (prefix == 0) return 0L;
        return (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL;
    }

    private static String dotted(long ip) {
        return String.format("%d.%d.%d.%d",
                (ip >>> 24) & 0xFF,
                (ip >>> 16) & 0xFF,
                (ip >>> 8) & 0xFF,
                ip & 0xFF);
    }

    private static String binary(long ip) {
        StringBuilder sb = new StringBuilder();
        for (int shift = 24; shift >= 0; shift -= 8) {
            int oct = (int) ((ip >>> shift) & 0xFF);
            String b = Integer.toBinaryString(oct);
            // mit führenden Nullen auf 8 Stellen auffüllen
            if (b.length() < 8) {
                sb.append("0".repeat(8 - b.length()));
            }
            sb.append(b);
            if (shift > 0) sb.append('.');
        }
        return sb.toString();
    }
}

