package so.alaz.refiller.network;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import so.alaz.refiller.Refiller;

/**
 * Payload types of protocol {@value #PROTOCOL}. Every identifier carries the protocol number, so a
 * client and server on different protocols see each other as not having Refiller.
 */
public final class RefillerPayloads {
    public static final int PROTOCOL = 2;

    private RefillerPayloads() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(QuickStackRequest.TYPE, QuickStackRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SortRequest.TYPE, SortRequest.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ServerHello.TYPE, ServerHello.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OperationResult.TYPE, OperationResult.CODEC);
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
        return new CustomPacketPayload.Type<>(Refiller.id(name + "_v" + PROTOCOL));
    }

    /** Asks the server to QuickStack. Every field is a client preference the server clamps or downgrades. */
    public record QuickStackRequest(int rangeH, int rangeV, boolean includeHotbar, int depositPolicy)
        implements CustomPacketPayload {
        public static final Type<QuickStackRequest> TYPE = typeOf("quickstack");
        public static final StreamCodec<ByteBuf, QuickStackRequest> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, QuickStackRequest::rangeH,
            ByteBufCodecs.VAR_INT, QuickStackRequest::rangeV,
            ByteBufCodecs.BOOL, QuickStackRequest::includeHotbar,
            ByteBufCodecs.VAR_INT, QuickStackRequest::depositPolicy,
            QuickStackRequest::new);

        @Override
        public Type<QuickStackRequest> type() {
            return TYPE;
        }
    }

    /** Asks the server to sort inventories of the menu with id {@code containerId}. */
    public record SortRequest(int containerId, int target, int sortMode) implements CustomPacketPayload {
        public static final Type<SortRequest> TYPE = typeOf("sort");
        public static final StreamCodec<ByteBuf, SortRequest> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SortRequest::containerId,
            ByteBufCodecs.VAR_INT, SortRequest::target,
            ByteBufCodecs.VAR_INT, SortRequest::sortMode,
            SortRequest::new);

        @Override
        public Type<SortRequest> type() {
            return TYPE;
        }
    }

    /** Sent on join: the server's protocol and the limits it applies. */
    public record ServerHello(int protocol, boolean enabled, int maxHorizontalRange, int maxVerticalRange,
                              boolean allowEmptyContainerDeposit) implements CustomPacketPayload {
        public static final Type<ServerHello> TYPE = typeOf("hello");
        public static final StreamCodec<ByteBuf, ServerHello> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ServerHello::protocol,
            ByteBufCodecs.BOOL, ServerHello::enabled,
            ByteBufCodecs.VAR_INT, ServerHello::maxHorizontalRange,
            ByteBufCodecs.VAR_INT, ServerHello::maxVerticalRange,
            ByteBufCodecs.BOOL, ServerHello::allowEmptyContainerDeposit,
            ServerHello::new);

        @Override
        public Type<ServerHello> type() {
            return TYPE;
        }
    }

    /** The committed outcome of one request. Counts are items actually moved, not planned. */
    public record OperationResult(int operation, int status, int itemsMoved, int containers)
        implements CustomPacketPayload {
        public static final Type<OperationResult> TYPE = typeOf("result");
        public static final StreamCodec<ByteBuf, OperationResult> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OperationResult::operation,
            ByteBufCodecs.VAR_INT, OperationResult::status,
            ByteBufCodecs.VAR_INT, OperationResult::itemsMoved,
            ByteBufCodecs.VAR_INT, OperationResult::containers,
            OperationResult::new);

        public static OperationResult of(OperationType operation, ResultStatus status, int itemsMoved, int containers) {
            return new OperationResult(operation.ordinal(), status.ordinal(), itemsMoved, containers);
        }

        public static OperationResult of(OperationType operation, ResultStatus status) {
            return of(operation, status, 0, 0);
        }

        public OperationType operationType() {
            return OperationType.byId(operation);
        }

        public ResultStatus resultStatus() {
            return ResultStatus.byId(status);
        }

        @Override
        public Type<OperationResult> type() {
            return TYPE;
        }
    }
}
