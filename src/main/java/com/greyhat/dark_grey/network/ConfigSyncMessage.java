package com.greyhat.dark_grey.network;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

/** 小配置沿用 Forge 原格式。大配置使用空字符串前缀、协议版本、解压长度和一个 GZIP 数据流。 */
public class ConfigSyncMessage implements IMessage {

    private static final int LEGACY_LIMIT = 16383;
    private static final int GZIP_VERSION = 1;
    private static final int MAX_JSON = 1024 * 1024;
    private static final int MAX_GZIP = 32000;
    private String json;
    private byte[] encoded;

    /** 激活新配置前完成编码。在线多人共用只读字节，不在登录或每位玩家的发包线程重复压缩。 */
    public static ConfigSyncMessage prepare(String json) {
        ConfigSyncMessage message=new ConfigSyncMessage(json);
        ByteBuf buf=io.netty.buffer.Unpooled.buffer();
        try {
            message.toBytes(buf);
            message.encoded=new byte[buf.readableBytes()];
            buf.readBytes(message.encoded);
        } finally { buf.release(); }
        return message;
    }

    public ConfigSyncMessage() {
        this("");
    }

    public ConfigSyncMessage(String json) {
        this.json = json == null ? "" : json;
    }

    public String getJson() {
        return json;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        encoded = null;
        int size = ByteBufUtils.readVarInt(buffer, 2);
        if (size != 0 || !buffer.isReadable()) {
            if (size < 0 || size > LEGACY_LIMIT || size != buffer.readableBytes()) {
                throw new IllegalArgumentException("配置消息长度无效");
            }
            json = buffer.toString(buffer.readerIndex(), size, StandardCharsets.UTF_8);
            buffer.skipBytes(size);
            return;
        }
        if (buffer.readableBytes() <= 5 || buffer.readUnsignedByte() != GZIP_VERSION) {
            throw new IllegalArgumentException("配置压缩协议无效");
        }
        int length = buffer.readInt();
        if (length < 1 || length > MAX_JSON || buffer.readableBytes() > MAX_GZIP) {
            throw new IllegalArgumentException("配置长度超限");
        }
        byte[] packed = new byte[buffer.readableBytes()];
        buffer.readBytes(packed);
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(packed))) {
            byte[] raw = new byte[length];
            int offset = 0;
            while (offset < length) {
                int count = gzip.read(raw, offset, length - offset);
                if (count < 0) throw new IOException("配置数据不完整");
                offset += count;
            }
            if (gzip.read() != -1) throw new IOException("配置长度不匹配");
            json = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(raw)).toString();
        } catch (IOException ex) {
            throw new IllegalArgumentException("无法解压配置", ex);
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        if (encoded != null) {
            buffer.writeBytes(encoded);
            return;
        }
        byte[] raw = json.getBytes(StandardCharsets.UTF_8);
        if (raw.length <= LEGACY_LIMIT) {
            ByteBufUtils.writeVarInt(buffer, raw.length, 2);
            buffer.writeBytes(raw);
            return;
        }
        if (raw.length > MAX_JSON) throw new IllegalArgumentException("配置过大");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(raw);
        } catch (IOException ex) {
            throw new IllegalStateException("无法压缩配置", ex);
        }
        if (out.size() > MAX_GZIP) throw new IllegalArgumentException("压缩配置超出单包限制");
        buffer.writeByte(0).writeByte(GZIP_VERSION).writeInt(raw.length).writeBytes(out.toByteArray());
    }
}