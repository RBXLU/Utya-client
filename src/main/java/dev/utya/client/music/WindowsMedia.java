package dev.utya.client.music;

import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.platform.win32.Guid.GUID;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.ptr.PointerByReference;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

final class WindowsMedia implements Media.Source {
	private static final NativeLibrary COM = NativeLibrary.getInstance("combase");
	private static final String MANAGER = "Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager";
	private final List<Pointer> held = new ArrayList<>();
	private final Pointer manager;

	WindowsMedia() throws Exception {
		com("RoInitialize", 1);
		PointerByReference name = new PointerByReference(), factory = new PointerByReference();
		check(com("WindowsCreateString", new WString(MANAGER), MANAGER.length(), name));
		check(com("RoGetActivationFactory", name.getValue(), new GUID("{2050c4ee-11a0-57de-aed7-c97c70338245}"), factory));
		com("WindowsDeleteString", name.getValue());
		held.add(factory.getValue());
		manager = await(factory.getValue(), 6);
		held.remove(manager);
		release();
	}

	private static int com(String name, Object... args) {
		return COM.getFunction(name).invokeInt(args);
	}

	private static void check(int code) throws IOException {
		if (code < 0) throw new IOException("0x" + Integer.toHexString(code));
	}

	private static int call(Pointer self, int index, Object... args) {
		Object[] all = new Object[args.length + 1];
		all[0] = self;
		System.arraycopy(args, 0, all, 1, args.length);
		return Function.getFunction(self.getPointer(0).getPointer(index * 8L)).invokeInt(all);
	}

	private @Nullable Pointer get(Pointer self, int index, Object... args) throws IOException {
		PointerByReference out = new PointerByReference();
		Object[] all = new Object[args.length + 1];
		System.arraycopy(args, 0, all, 0, args.length);
		all[args.length] = out;
		check(call(self, index, all));
		if (out.getValue() != null) held.add(out.getValue());
		return out.getValue();
	}

	private Pointer await(Pointer self, int index) throws Exception {
		Pointer action = get(self, index), info = get(action, 0, new GUID("{00000036-0000-0000-C000-000000000046}"));
		IntByReference status = new IntByReference();
		for (int i = 0; i < 300 && status.getValue() == 0; i++) {
			if (i > 0) Thread.sleep(10);
			check(call(info, 7, status));
		}
		if (status.getValue() != 1) throw new IOException("Async status " + status.getValue());
		return get(action, 8);
	}

	private static String text(Pointer self, int index) throws IOException {
		PointerByReference out = new PointerByReference();
		check(call(self, index, out));
		String text = COM.getFunction("WindowsGetStringRawBuffer").invokePointer(new Object[] {out.getValue(), null}).getWideString(0);
		com("WindowsDeleteString", out.getValue());
		return text;
	}

	private static long millis(Pointer self, int index) throws IOException {
		LongByReference out = new LongByReference();
		check(call(self, index, out));
		return out.getValue() / 10_000;
	}

	private void release() {
		held.forEach(p -> call(p, 2));
		held.clear();
	}

	@Override
	public Media.@Nullable Track read() throws Exception {
		try {
			Pointer session = get(manager, 6);
			if (session == null) return null;
			Pointer info = get(session, 9), line = get(session, 8), media = await(session, 7);
			IntByReference status = new IntByReference();
			check(call(info, 7, status));
			String title = text(media, 6);
			long start = millis(line, 6), at = millis(line, 11) - 11_644_473_600_000L;
			return title.isBlank() ? null : new Media.Track(title, text(media, 9), status.getValue() == 4, at > 0 ? Math.max(0, millis(line, 7) - start) : 0, millis(line, 10) - start, at, null);
		} finally {
			release();
		}
	}

	@Override
	public byte @Nullable [] cover() throws Exception {
		try {
			Pointer session = get(manager, 6), picture = session == null ? null : get(await(session, 7), 15);
			if (picture == null) return null;
			PointerByReference stream = new PointerByReference();
			check(NativeLibrary.getInstance("shcore").getFunction("CreateStreamOverRandomAccessStream").invokeInt(new Object[] {await(picture, 6), new GUID("{0000000C-0000-0000-C000-000000000046}"), stream}));
			held.add(stream.getValue());
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			IntByReference count = new IntByReference();
			try (Memory buffer = new Memory(1 << 16)) {
				do {
					check(call(stream.getValue(), 3, buffer, 1 << 16, count));
					out.write(buffer.getByteArray(0, count.getValue()));
				} while (count.getValue() > 0 && out.size() < 1 << 23);
			}
			return out.toByteArray();
		} finally {
			release();
		}
	}

	@Override
	public void press(Media.Button button) throws Exception {
		try {
			Pointer session = get(manager, 6);
			if (session != null) get(session, switch (button) {
				case PREVIOUS -> 17;
				case TOGGLE -> 20;
				case NEXT -> 16;
			});
		} finally {
			release();
		}
	}
}
