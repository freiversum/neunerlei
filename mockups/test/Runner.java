import java.util.*; import java.io.*; import java.lang.reflect.*;
import android.content.SharedPreferences;
import org.secuso.privacyfriendlysudoku.controller.*; import org.secuso.privacyfriendlysudoku.controller.helper.*;
import org.secuso.privacyfriendlysudoku.game.*;
/** Liest Partien (Größe, Vorgabe, Einstellungen, Eingaben) und gibt nach jeder Eingabe den Zustand des Originals aus. */
public class Runner {
  public static void main(String[] a) throws Exception {
    BufferedReader in = new BufferedReader(new InputStreamReader(System.in)); String l;
    PrintStream out = new PrintStream(new BufferedOutputStream(System.out, 1 << 16));
    while ((l = in.readLine()) != null) {
      String[] p = l.split(";"); int n = Integer.parseInt(p[0]);
      int[] lev = Arrays.stream(p[1].split(",")).mapToInt(Integer::parseInt).toArray();
      final Map<String,Boolean> pr = new HashMap<>();
      pr.put("pref_automatic_note_deletion", p[2].charAt(0)=='1'); pr.put("pref_highlightInputError", p[2].charAt(1)=='1'); pr.put("pref_timer_reset", p[2].charAt(2)=='1');
      SharedPreferences sp = (SharedPreferences) Proxy.newProxyInstance(Runner.class.getClassLoader(), new Class[]{SharedPreferences.class},
        (o, m, x) -> m.getName().equals("getBoolean") ? pr.getOrDefault(x[0], (Boolean) x[1]) : x != null && x.length > 1 ? x[1] : null);
      GameType t = GameType.valueOf("Default_" + n + "x" + n);
      GameController g = new GameController(t, sp, null); g.deleteTimer();
      g.loadLevel(new GameInfoContainer(1, GameDifficulty.Easy, t, lev, null, null));
      for (String s : p[3].split(",")) {
        int v = s.length() > 1 ? Integer.parseInt(s.substring(1)) : 0;
        switch (s.charAt(0)) {
          case 'c': g.selectCell(v / n, v % n); break; case 'v': g.selectValue(v); break;
          case 'n': g.setNoteStatus(!g.getNoteStatus()); break; case 'd': g.deleteSelectedCellsValue(); break;
          case 'u': g.UnDo(); break; case 'r': g.ReDo(); break; case 'h': g.hint(); break; case 'x': g.resetLevel(); break;
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n * n; i++) { GameCell c = g.getGameCell(i / n, i % n); int m = 0; for (int k = 0; k < n; k++) if (c.getNotes()[k]) m |= 1 << k; b.append(c.getValue()).append('.').append(m).append(' '); }
        TreeSet<String> e = new TreeSet<>();
        for (CellConflict c : g.getErrorList()) { int x = c.getRowCell1()*n+c.getColCell1(), y = c.getRowCell2()*n+c.getColCell2(); e.add(Math.min(x,y)+"-"+Math.max(x,y)); }
        b.append('|').append(g.getSelectedRow()).append(',').append(g.getSelectedCol()).append(',').append(g.getSelectedValue()).append(',').append(g.getHighlightedValue())
         .append(',').append(g.getNoteStatus()).append(',').append(g.isUndoAvailable()).append(',').append(g.isRedoAvailable()).append(',').append(g.getUsedHints()).append('|').append(String.join(" ", e));
        out.println(b);
      }
    }
    out.flush(); System.exit(0);
  }
}
