package openblocks.events;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.UUID;

import openmods.network.event.EventDirection;
import openmods.network.event.NetworkEvent;
import openmods.network.event.NetworkEventMeta;

@NetworkEventMeta(direction = EventDirection.S2C)
public class GraveRetrievedNetworkEvent extends NetworkEvent {

    private UUID ownerId;
    private int dimension;
    private long deathTime;
    private int x;
    private int z;

    public GraveRetrievedNetworkEvent() {}

    public GraveRetrievedNetworkEvent(UUID ownerId, int dimension, long deathTime, int x, int z) {
        this.ownerId = ownerId;
        this.dimension = dimension;
        this.deathTime = deathTime;
        this.x = x;
        this.z = z;
    }

    @Override
    protected void readFromStream(DataInput input) throws IOException {
        final long mostSigBits = input.readLong();
        final long leastSigBits = input.readLong();
        ownerId = new UUID(mostSigBits, leastSigBits);
        dimension = input.readInt();
        deathTime = input.readLong();
        x = input.readInt();
        z = input.readInt();
    }

    @Override
    protected void writeToStream(DataOutput output) throws IOException {
        output.writeLong(ownerId.getMostSignificantBits());
        output.writeLong(ownerId.getLeastSignificantBits());
        output.writeInt(dimension);
        output.writeLong(deathTime);
        output.writeInt(x);
        output.writeInt(z);
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public int getDimension() {
        return dimension;
    }

    public long getDeathTime() {
        return deathTime;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }
}
