package local.retroid.client.protocol;

/** Something the builders write into a {@link Sink}: an item, a part, a whole content, an action... */
public interface Writable {
    void writeTo(Sink sink);
}
