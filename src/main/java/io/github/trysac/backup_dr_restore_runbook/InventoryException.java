package io.github.trysac.backup_dr_restore_runbook;

/** Raised when an inventory cannot be read or parsed, or when the command line is invalid. */
public final class InventoryException extends IllegalArgumentException {
  private static final long serialVersionUID = 1L;

  private final String code;

  /**
   * Creates the error.
   *
   * @param code stable machine-readable code
   * @param message human-readable message, never longer than a short excerpt of the input
   */
  public InventoryException(String code, String message) {
    super(message);
    this.code = code;
  }

  /**
   * Returns the stable machine-readable code of this error.
   *
   * @return the code, for example {@code syntax} or {@code bad_number}
   */
  public String code() {
    return code;
  }
}
