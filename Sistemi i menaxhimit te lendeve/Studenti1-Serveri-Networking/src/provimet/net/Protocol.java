package provimet.net;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Protokolli i komunikimit mbi TCP.
 *
 * <pre>
 * Korniza:    int gjatësia | byte[gjatësia] përmbajtja
 * Kërkesa:    int id | UTF komanda | int n | n x UTF argumenti
 * Përgjigjja: int id | UTF statusi | UTF kodi | UTF mesazhi | int rreshta | (int kolona | kolona x UTF)*
 * </pre>
 *
 * TCP është rrjedhë bajtësh pa kufij mesazhesh, prandaj gjatësia dërgohet para përmbajtjes.
 * Falë saj, një kërkesë me përmbajtje të gabuar refuzohet pa e prishur leximin e kërkesës tjetër.
 */
public final class Protocol {

    public static final int DEFAULT_PORT = 5050;
    /** Kërkesat janë të vogla; kufiri e mbron memorien e serverit. */
    public static final int MAX_REQUEST_BYTES = 64 * 1024;
    public static final int MAX_RESPONSE_BYTES = 16 * 1024 * 1024;
    private static final int MAX_ARGS = 32;

    private Protocol() {
    }

    // ---------- Kornizat ----------

    public static void writeFrame(DataOutputStream out, byte[] body) throws IOException {
        out.writeInt(body.length);
        out.write(body);
    }

    /** Lexon një kornizë të plotë. Hedh EOFException kur ana tjetër e ka mbyllur lidhjen. */
    public static byte[] readFrame(DataInputStream in, int maxBytes) throws IOException {
        int length = in.readInt();
        if (length <= 0 || length > maxBytes) {
            throw new ProtocolException("Gjatësi e pavlefshme e mesazhit: " + length, true);
        }
        byte[] body = new byte[length];
        in.readFully(body);
        return body;
    }

    // ---------- Kërkesat ----------

    public static byte[] encode(Request request) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(request.id());
        out.writeUTF(request.command());
        out.writeInt(request.args().size());
        for (String arg : request.args()) {
            out.writeUTF(arg);
        }
        return bytes.toByteArray();
    }

    public static Request decodeRequest(byte[] body) throws ProtocolException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(body))) {
            int id = in.readInt();
            String command = in.readUTF();
            int count = in.readInt();
            if (count < 0 || count > MAX_ARGS) {
                throw new ProtocolException("Numër i pavlefshëm argumentesh: " + count, false);
            }
            List<String> args = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                args.add(in.readUTF());
            }
            if (in.available() > 0) {
                throw new ProtocolException("Mesazhi ka të dhëna të tepërta", false);
            }
            return new Request(id, command, args);
        } catch (ProtocolException e) {
            throw e;
        } catch (IOException e) {
            throw new ProtocolException("Kërkesë e palexueshme", false);
        }
    }

    // ---------- Përgjigjet ----------

    public static byte[] encode(Response response) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(response.id());
        out.writeUTF(response.status().name());
        out.writeUTF(response.code());
        out.writeUTF(response.message());
        out.writeInt(response.rows().size());
        for (List<String> row : response.rows()) {
            out.writeInt(row.size());
            for (String column : row) {
                out.writeUTF(column);
            }
        }
        return bytes.toByteArray();
    }

    public static Response decodeResponse(byte[] body) throws ProtocolException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(body))) {
            int id = in.readInt();
            Response.Status status = Response.Status.valueOf(in.readUTF());
            String code = in.readUTF();
            String message = in.readUTF();
            int rowCount = in.readInt();
            List<List<String>> rows = new ArrayList<>();
            for (int i = 0; i < rowCount; i++) {
                int columns = in.readInt();
                List<String> row = new ArrayList<>();
                for (int c = 0; c < columns; c++) {
                    row.add(in.readUTF());
                }
                rows.add(row);
            }
            return new Response(id, status, code, message, rows);
        } catch (EOFException | IllegalArgumentException e) {
            throw new ProtocolException("Përgjigje e palexueshme nga serveri", true);
        } catch (ProtocolException e) {
            throw e;
        } catch (IOException e) {
            throw new ProtocolException("Përgjigje e palexueshme nga serveri", true);
        }
    }
}
