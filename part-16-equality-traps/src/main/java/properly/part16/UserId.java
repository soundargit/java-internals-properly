package properly.part16;

/** The fix for Trap 2: a typed ID, so a raw int or Integer can't be used as the key by mistake. */
public record UserId(long value) {
}
