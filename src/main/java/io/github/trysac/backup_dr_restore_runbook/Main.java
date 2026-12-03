package io.github.trysac.backup_dr_restore_runbook;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** The drplan command line: {@code check} and {@code render} an inventory file. */
public final class Main {
  private static final String USAGE =
      "usage: drplan check|render <inventory.yaml> [--format json|md] [--as-of YYYY-MM-DD]";

  private Main() {}

  private record Options(String command, String file, boolean json, LocalDate asOf) {}

  /**
   * Process entry point; exits with the code returned by {@link #run}.
   *
   * @param args command line arguments
   */
  public static void main(String[] args) {
    PrintStream out = new PrintStream(System.out, false, StandardCharsets.UTF_8);
    PrintStream err = new PrintStream(System.err, false, StandardCharsets.UTF_8);
    int code = run(args, out, err);
    out.flush();
    err.flush();
    System.exit(code);
  }

  /**
   * Runs the command line and returns the exit code.
   *
   * @param args command line arguments
   * @param out stream for the report
   * @param err stream for usage and input errors
   * @return 0 without findings, 1 with findings, 2 on a usage or input error
   */
  public static int run(String[] args, PrintStream out, PrintStream err) {
    Options options;
    Inventory inventory;
    try {
      options = parse(args);
      inventory = load(options.file());
    } catch (InventoryException e) {
      err.println("drplan: " + e.getMessage());
      if (e.code().equals("usage")) {
        err.println(USAGE);
      }
      return 2;
    }
    LocalDate asOf = options.asOf() != null ? options.asOf() : inventory.asOf();
    if (!options.command().equals("render")
        && asOf == null
        && inventory.systems().stream().anyMatch(s -> s.lastRestoreTest() != null)) {
      err.println("drplan: no reference date: set as_of in the inventory or pass --as-of");
      return 2;
    }
    if (options.command().equals("render")) {
      out.print(Report.runbook(inventory, asOf));
      return 0;
    }
    List<Finding> findings = Rules.checkAll(inventory, asOf);
    int systems = inventory.systems().size();
    if (options.json()) {
      out.print(Report.checkJson(systems, asOf, findings));
    } else {
      out.print(Report.checkMarkdown(systems, asOf, findings));
    }
    return findings.isEmpty() ? 0 : 1;
  }

  private static InventoryException usage(String message) {
    return new InventoryException("usage", message);
  }

  private static Options parse(String[] args) {
    if (args.length == 0) {
      throw usage("missing command");
    }
    String command = args[0];
    if (!command.equals("check") && !command.equals("render")) {
      throw usage("unknown command " + Report.clip(command));
    }
    String file = null;
    boolean json = false;
    LocalDate asOf = null;
    int i = 1;
    while (i < args.length) {
      String arg = args[i];
      if (arg.equals("--format")) {
        i++;
        if (i >= args.length) {
          throw usage("--format needs a value");
        }
        if (args[i].equals("json")) {
          json = true;
        } else if (args[i].equals("md")) {
          json = false;
        } else {
          throw usage("unknown format " + Report.clip(args[i]));
        }
      } else if (arg.equals("--as-of")) {
        i++;
        if (i >= args.length) {
          throw usage("--as-of needs a value");
        }
        try {
          asOf = LocalDate.parse(args[i]);
        } catch (DateTimeParseException e) {
          throw usage("--as-of must be a date as YYYY-MM-DD");
        }
      } else if (arg.startsWith("--")) {
        throw usage("unknown option " + Report.clip(arg));
      } else if (file != null) {
        throw usage("only one inventory file is accepted");
      } else {
        file = arg;
      }
      i++;
    }
    if (file == null) {
      throw usage("missing inventory file");
    }
    if (command.equals("render") && json) {
      throw usage("render supports only --format md");
    }
    return new Options(command, file, json, asOf);
  }

  private static Inventory load(String file) {
    try {
      Path path = Path.of(file);
      if (Files.size(path) > InventoryParser.MAX_CHARS) {
        throw new InventoryException("too_large", "inventory file is too large");
      }
      return InventoryParser.parse(Files.readString(path, StandardCharsets.UTF_8));
    } catch (IOException | InvalidPathException e) {
      throw new InventoryException("unreadable", "cannot read " + Report.clip(file));
    }
  }
}
