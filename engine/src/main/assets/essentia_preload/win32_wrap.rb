# win32_wrap.rb
# Author: Ancurio (2014)
# https://github.com/Ancurio/mkxp/issues/73
# https://pastebin.com/zXW1hdrx

# Creative Commons CC0: To the extent possible under law, Ancurio has waived
# all copyright and related or neighboring rights to win32_wrap.rb.
# https://creativecommons.org/publicdomain/zero/1.0/

# Edits by Splendide Imaginarius (2023-2024) also CC0.

# This preload script provides a subset of Win32API in a cross-platform way, so
# you can play Win32API-based games on Linux and macOS.

# To tweak behavior, you can set the following Win32API class constants in an
# earlier preload script (these are usually only helpful for debugging):
#
# NATIVE_ON_WINDOWS=false
# TOLERATE_ERRORS=false
# LOG_NATIVE=true

module Scancodes
	SDL = { :UNKNOWN => 0x00,
		:A => 0x04, :B => 0x05, :C => 0x06, :D => 0x07,
		:E => 0x08, :F => 0x09, :G => 0x0A, :H => 0x0B,
		:I => 0x0C, :J => 0x0D, :K => 0x0E, :L => 0x0F,
		:M => 0x10, :N => 0x11, :O => 0x12, :P => 0x13,
		:Q => 0x14, :R => 0x15, :S => 0x16, :T => 0x17,
		:U => 0x18, :V => 0x19, :W => 0x1A, :X => 0x1B,
		:Y => 0x1C, :Z => 0x1D, :N1 => 0x1E, :N2 => 0x1F,
		:N3 => 0x20, :N4 => 0x21, :N5 => 0x22, :N6 => 0x23,
		:N7 => 0x24, :N8 => 0x25, :N9 => 0x26, :N0 => 0x27,
		:RETURN => 0x28, :ESCAPE => 0x29, :BACKSPACE => 0x2A, :TAB => 0x2B,
		:SPACE => 0x2C, :MINUS => 0x2D, :EQUALS => 0x2E, :LEFTBRACKET => 0x2F,
		:RIGHTBRACKET => 0x30, :BACKSLASH => 0x31, :NONUSHASH => 0x32, :SEMICOLON => 0x33,
		:APOSTROPHE => 0x34, :GRAVE => 0x35, :COMMA => 0x36, :PERIOD => 0x37,
		:SLASH => 0x38, :CAPSLOCK => 0x39, :F1 => 0x3A, :F2 => 0x3B,
		:F3 => 0x3C, :F4 => 0x3D, :F5 => 0x3E, :F6 => 0x3F,
		:F7 => 0x40, :F8 => 0x41, :F9 => 0x42, :F10 => 0x43,
		:F11 => 0x44, :F12 => 0x45, :PRINTSCREEN => 0x46, :SCROLLLOCK => 0x47,
		:PAUSE => 0x48, :INSERT => 0x49, :HOME => 0x4A, :PAGEUP => 0x4B,
		:DELETE => 0x4C, :END => 0x4D, :PAGEDOWN => 0x4E, :RIGHT => 0x4F,
		:LEFT => 0x50, :DOWN => 0x51, :UP => 0x52, :NUMLOCKCLEAR => 0x53,
		:KP_DIVIDE => 0x54, :KP_MULTIPLY => 0x55, :KP_MINUS => 0x56, :KP_PLUS => 0x57,
		:KP_ENTER => 0x58, :KP_1 => 0x59, :KP_2 => 0x5A, :KP_3 => 0x5B,
		:KP_4 => 0x5C, :KP_5 => 0x5D, :KP_6 => 0x5E, :KP_7 => 0x5F,
		:KP_8 => 0x60, :KP_9 => 0x61, :KP_0 => 0x62, :KP_PERIOD => 0x63,
		:NONUSBACKSLASH => 0x64, :APPLICATION => 0x65, :POWER => 0x66, :KP_EQUALS => 0x67,
		:F13 => 0x68, :F14 => 0x69, :F15 => 0x6A, :F16 => 0x6B,
		:F17 => 0x6C, :F18 => 0x6D, :F19 => 0x6E, :F20 => 0x6F,
		:F21 => 0x70, :F22 => 0x71, :F23 => 0x72, :F24 => 0x73,
		:EXECUTE => 0x74, :HELP => 0x75, :MENU => 0x76, :SELECT => 0x77,
		:STOP => 0x78, :AGAIN => 0x79, :UNDO => 0x7A, :CUT => 0x7B,
		:COPY => 0x7C, :PASTE => 0x7D, :FIND => 0x7E, :MUTE => 0x7F,
		:VOLUMEUP => 0x80, :VOLUMEDOWN => 0x81, :LOCKINGCAPSLOCK => 0x82, :LOCKINGNUMLOCK => 0x83,
		:LOCKINGSCROLLLOCK => 0x84, :KP_COMMA => 0x85, :KP_EQUALSAS400 => 0x86, :INTERNATIONAL1 => 0x87,
		:INTERNATIONAL2 => 0x88, :INTERNATIONAL3 => 0x89, :INTERNATIONAL4 => 0x8A, :INTERNATIONAL5 => 0x8B,
		:INTERNATIONAL6 => 0x8C, :INTERNATIONAL7 => 0x8D, :INTERNATIONAL8 => 0x8E, :INTERNATIONAL9 => 0x8F,
		:LANG1 => 0x90, :LANG2 => 0x91, :LANG3 => 0x92, :LANG4 => 0x93,
		:LANG5 => 0x94, :LANG6 => 0x95, :LANG7 => 0x96, :LANG8 => 0x97,
		:LANG9 => 0x98, :ALTERASE => 0x99, :SYSREQ => 0x9A, :CANCEL => 0x9B,
		:CLEAR => 0x9C, :PRIOR => 0x9D, :RETURN2 => 0x9E, :SEPARATOR => 0x9F,
		:OUT => 0xA0, :OPER => 0xA1, :CLEARAGAIN => 0xA2, :CRSEL => 0xA3,
		:EXSEL => 0xA4, :KP_00 => 0xB0, :KP_000 => 0xB1, :THOUSANDSSEPARATOR => 0xB2,
		:DECIMALSEPARATOR => 0xB3, :CURRENCYUNIT => 0xB4, :CURRENCYSUBUNIT => 0xB5, :KP_LEFTPAREN => 0xB6,
		:KP_RIGHTPAREN => 0xB7, :KP_LEFTBRACE => 0xB8, :KP_RIGHTBRACE => 0xB9, :KP_TAB => 0xBA,
		:KP_BACKSPACE => 0xBB, :KP_A => 0xBC, :KP_B => 0xBD, :KP_C => 0xBE,
		:KP_D => 0xBF, :KP_E => 0xC0, :KP_F => 0xC1, :KP_XOR => 0xC2,
		:KP_POWER => 0xC3, :KP_PERCENT => 0xC4, :KP_LESS => 0xC5, :KP_GREATER => 0xC6,
		:KP_AMPERSAND => 0xC7, :KP_DBLAMPERSAND => 0xC8, :KP_VERTICALBAR => 0xC9, :KP_DBLVERTICALBAR => 0xCA,
		:KP_COLON => 0xCB, :KP_HASH => 0xCC, :KP_SPACE => 0xCD, :KP_AT => 0xCE,
		:KP_EXCLAM => 0xCF, :KP_MEMSTORE => 0xD0, :KP_MEMRECALL => 0xD1, :KP_MEMCLEAR => 0xD2,
		:KP_MEMADD => 0xD3, :KP_MEMSUBTRACT => 0xD4, :KP_MEMMULTIPLY => 0xD5, :KP_MEMDIVIDE => 0xD6,
		:KP_PLUSMINUS => 0xD7, :KP_CLEAR => 0xD8, :KP_CLEARENTRY => 0xD9, :KP_BINARY => 0xDA,
		:KP_OCTAL => 0xDB, :KP_DECIMAL => 0xDC, :KP_HEXADECIMAL => 0xDD, :LCTRL => 0xE0,
		:LSHIFT => 0xE1, :LALT => 0xE2, :LGUI => 0xE3, :RCTRL => 0xE4,
		:RSHIFT => 0xE5, :RALT => 0xE6, :RGUI => 0xE7, :MODE => 0x101,
		:AUDIONEXT => 0x102, :AUDIOPREV => 0x103, :AUDIOSTOP => 0x104, :AUDIOPLAY => 0x105,
		:AUDIOMUTE => 0x106, :MEDIASELECT => 0x107, :WWW => 0x108, :MAIL => 0x109,
		:CALCULATOR => 0x10A, :COMPUTER => 0x10B, :AC_SEARCH => 0x10C, :AC_HOME => 0x10D,
		:AC_BACK => 0x10E, :AC_FORWARD => 0x10F, :AC_STOP => 0x110, :AC_REFRESH => 0x111,
		:AC_BOOKMARKS => 0x112, :BRIGHTNESSDOWN => 0x113, :BRIGHTNESSUP => 0x114, :DISPLAYSWITCH => 0x115,
		:KBDILLUMTOGGLE => 0x116, :KBDILLUMDOWN => 0x117, :KBDILLUMUP => 0x118, :EJECT => 0x119,
		:SLEEP => 0x11A, :APP1 => 0x11B, :APP2 => 0x11C
	}

	SDL.default = SDL[:UNKNOWN]

	WIN32 = {
		:LBUTTON => 0x01, :RBUTTON => 0x02, :MBUTTON => 0x04,

		:BACK => 0x08, :TAB => 0x09, :RETURN => 0x0D, :SHIFT => 0x10,
		:CONTROL => 0x11, :MENU => 0x12, :PAUSE => 0x13, :CAPITAL => 0x14,
		:ESCAPE => 0x1B, :SPACE => 0x20, :PRIOR => 0x21, :NEXT => 0x22,
		:END => 0x23, :HOME => 0x24, :LEFT => 0x25, :UP => 0x26,
		:RIGHT => 0x27, :DOWN => 0x28, :PRINT => 0x2A, :INSERT => 0x2D,
		:DELETE => 0x2E,

		:N0 => 0x30, :N1 => 0x31, :N2 => 0x32, :N3 => 0x33,
		:N4 => 0x34, :N5 => 0x35, :N6 => 0x36, :N7 => 0x37, :N8 => 0x38,
		:N9 => 0x39,

		:A => 0x41, :B => 0x42, :C => 0x43, :D => 0x44, :E => 0x45, :F => 0x46,
		:G => 0x47, :H => 0x48, :I => 0x49, :J => 0x4A, :K => 0x4B, :L => 0x4C,
		:M => 0x4D, :N => 0x4E, :O => 0x4F, :P => 0x50, :Q => 0x51, :R => 0x52,
		:S => 0x53, :T => 0x54, :U => 0x55, :V => 0x56, :W => 0x57, :X => 0x58,
		:Y => 0x59, :Z => 0x5A,

		:LWIN => 0x5B, :RWIN => 0x5C,

		:NUMPAD0 => 0x60, :NUMPAD1 => 0x61, :NUMPAD2 => 0x62, :NUMPAD3 => 0x63,
		:NUMPAD4 => 0x64, :NUMPAD5 => 0x65, :NUMPAD6 => 0x66, :NUMPAD7 => 0x67,
		:NUMPAD8 => 0x68, :NUMPAD9 => 0x69,
		:MULTIPLY => 0x6A, :ADD => 0x6B, :SEPARATOR => 0x6C, :SUBSTRACT => 0x6D,
		:DECIMAL => 0x6E, :DIVIDE => 0x6F,

		:F1 => 0x70, :F2 => 0x71, :F3 => 0x72, :F4 => 0x73,
		:F5 => 0x74, :F6 => 0x75, :F7 => 0x76, :F8 => 0x77,
		:F9 => 0x78, :F10 => 0x79, :F11 => 0x7A, :F12 => 0x7B,
		:F13 => 0x7C, :F14 => 0x7D, :F15 => 0x7E, :F16 => 0x7F,
		:F17 => 0x80, :F18 => 0x81, :F19 => 0x82, :F20 => 0x83,
		:F21 => 0x84, :F22 => 0x85, :F23 => 0x86, :F24 => 0x87,

		:NUMLOCK => 0x90, :SCROLL => 0x91,
		:LSHIFT => 0xA0, :RSHIFT => 0xA1, :LCONTROL => 0xA2, :RCONTROL => 0xA3,
		:LMENU => 0xA4, :RMENU => 0xA5,
		
		:OEM_1 => 0xBA,
		:OEM_PLUS => 0xBB, :OEM_COMMA => 0xBC, :OEM_MINUS => 0xBD, :OEM_PERIOD => 0xBE,
		:OEM_2 => 0xBF, :OEM_3 => 0xC0, :OEM_4 => 0xDB, :OEM_5 => 0xDC,
		:OEM_6 => 0xDD, :OEM_7 => 0xDE
	}

	WIN32INV = WIN32.invert

	WIN2SDL = {
		:BACK => :BACKSPACE,
		:CAPITAL => :CAPSLOCK,
		:PRIOR => :PAGEUP, :NEXT => :PAGEDOWN,
		:PRINT => :PRINTSCREEN,

		:LWIN => :LGUI, :RWIN => :RGUI,

		:NUMPAD0 => :KP_0, :NUMPAD1 => :KP_1, :NUMPAD2 => :KP_2, :NUMPAD3 => :KP_3,
		:NUMPAD4 => :KP_4, :NUMPAD5 => :KP_5, :NUMPAD6 => :KP_6, :NUMPAD7 => :KP_7,
		:NUMPAD8 => :KP_8, :NUMPAD9 => :KP_9,
		:MULTIPLY => :KP_MULTIPLY, :ADD => :KP_PLUS, :SUBSTRACT => :KP_MINUS,
		:DECIMAL => :KP_DECIMAL, :DIVIDE => :KP_DIVIDE,

		:NUMLOCK => :NUMLOCKCLEAR, :SCROLL => :SCROLLLOCK,
		:LCONTROL => :LCTRL, :RCONTROL => :RCTRL,
		:LMENU => :LALT, :RMENU => :RALT,
		
		# These are OEM and can vary by country
		# Values taken from Joiplay's src/input.cpp
		:OEM_1 => :SEMICOLON,
		:OEM_PLUS => :EQUALS, :OEM_COMMA => :COMMA, :OEM_MINUS => :MINUS, :OEM_PERIOD => :PERIOD,
		:OEM_2 => :SLASH, :OEM_3 => :GRAVE, :OEM_4 => :LEFTBRACKET, :OEM_5 => :BACKSLASH,
		:OEM_6 => :RIGHTBRACKET, :OEM_7 => :APOSTROPHE
	}

	WIN2SDL.default = :UNKNOWN
end

$win32KeyStates = nil

module Graphics
	class << self
		alias_method(:win32wrap_update, :update)
		def update
			win32wrap_update
			$win32KeyStates = nil
		end
	end
end

def get_raw_keystates
	if $win32KeyStates == nil
		# Essentia: the live keyboard (old Essentials replaces Input.update, so
		# the engine's own copy would never change and no key would work)
		$win32KeyStates = Input.respond_to?(:essentia_live_keys) ? Input.essentia_live_keys : Input.raw_key_states
	end

	return $win32KeyStates
end

def common_keystate(vkey)
	vkey_name = Scancodes::WIN32INV[vkey]

	states = get_raw_keystates
	pressed = false

	if vkey_name == :LBUTTON
		pressed = Input.press?(Input::MOUSELEFT)
	elsif vkey_name == :RBUTTON
		pressed = Input.press?(Input::MOUSERIGHT)
	elsif vkey_name == :MBUTTON
		pressed = Input.press?(Input::MOUSEMIDDLE)
	elsif vkey_name == :SHIFT
		pressed = double_state(states, :LSHIFT, :RSHIFT)
	elsif vkey_name == :MENU
		pressed = double_state(states, :LALT, :RALT)
	elsif vkey_name == :CONTROL
		pressed = double_state(states, :LCTRL, :RCTRL)
	else
		scan = nil
		if Scancodes::SDL.key?(vkey_name)
			scan = vkey_name
		else
			scan = Scancodes::WIN2SDL[vkey_name]
		end

		pressed = state_pressed(states, scan)
	end

	return pressed ? 1 : 0
end

def memcpy_string(dst, src)
	i = 0
	src.each_byte do |b|
		dst.setbyte(i, b)
		i += 1
	end
end

def state_pressed(states, sdl_scan)
	return states[Scancodes::SDL[sdl_scan]]
end

def double_state(states, left, right)
	return state_pressed(states, left) || state_pressed(states, right)
end

module Win32API_Impl
	module User32
		class Keybd_event
			Seq = [
				[0xA4, 0, 0, 0],
				[0xD, 0, 0, 0],
				[0xD, 0, 2, 0],
				[0xA4, 0, 2, 0]]
			Seq2 = [
				[0x12, 0, 0, 0],
				[0xD, 0, 0, 0],
				[0xD, 0, 2, 0],
				[0x12, 0, 2, 0]]
			def initialize
				@index = 0
			end
			def call(args)
				seq = [args[0], args[1], args[2], args[3]]

				if seq == Seq[@index] or seq == Seq2[@index]
					@index += 1
				else
					@index = 0
				end

				if @index == 4
					@index = 0
					Graphics.fullscreen = !Graphics.fullscreen
				end
			end
		end

		class GetKeyState
			def call(vkey)
				return common_keystate(vkey[0])
			end
		end
		class GetAsyncKeyState
			PRESSED_BIT = (1 << 15)
			def call(vkey)
				return common_keystate(vkey[0]) == 1 ? PRESSED_BIT : 0
			end
		end
		class GetKeyboardState
			PRESSED_BIT = 0x80
			def call(args)
				out_states = args[0]

				Scancodes::WIN32.each do |name, val|
					pressed = common_keystate(val) == 1

					out_states.setbyte(val, pressed ? PRESSED_BIT : 0)
				end
				return 1
			end
		end

		class ShowCursor
			def initialize
				@cursor_count = 0
			end
			def call(args)
				if args[0] == 1
					@cursor_count += 1
				else
					@cursor_count -= 1
				end

				Graphics.show_cursor = @cursor_count >= 0
			end
		end

		class GetCursorPos
			def call(args)
				out = [Input.mouse_x, Input.mouse_y].pack('ll')
				memcpy_string(args[0], out)
				return 1
			end
		end

		class GetClientRect
			def call(args)
				return 0 if args[0] != 42
				rect = [0, 0, 640, 480]
				begin
					rect[2] = Graphics.width
					rect[3] = Graphics.height
				rescue
				end
				memcpy_string(args[1], rect.pack('l4'))
				return 1
			end
		end

		class ScreenToClient
			def call(args)
				return 1
			end
		end

		class FindWindowA
			def call(args)
				if args[0] == "RGSS Player"
					return 42
				else
					return 0
				end
			end
		end
	end
end

# Essentia: more window functions old games use to find their own window
# (there is only one window: the game's, number 42).
module Win32API_Impl
	module User32
		RGSS_HWND = 42

		def self.rgss_window?(name)
			name.nil? || name == 0 || name == "" || name == "RGSS Player"
		end

		class FindWindowA
			def call(args)
				User32.rgss_window?(args[0]) ? RGSS_HWND : 0
			end
		end
		class FindWindow < FindWindowA; end
		class FindWindowW < FindWindowA; end

		class FindWindowExA
			def call(args)
				User32.rgss_window?(args[2]) ? RGSS_HWND : 0
			end
		end
		class FindWindowEx < FindWindowExA; end
		class FindWindowExW < FindWindowExA; end

		class GetActiveWindow
			def call(args); RGSS_HWND; end
		end
		class GetForegroundWindow < GetActiveWindow; end
		class GetFocus < GetActiveWindow; end

		class GetSystemMetrics
			def call(args)
				case args[0]
				when 0, 16, 78 then Graphics.width
				when 1, 17, 79 then Graphics.height
				else 0
				end
			end
		end

		class GetWindowRect
			def call(args)
				memcpy_string(args[1], [0, 0, Graphics.width, Graphics.height].pack('l4'))
				1
			end
		end

		class GetDesktopWindow
			def call(args); RGSS_HWND; end
		end

		class GetWindowThreadProcessId
			def call(args); 1; end
		end

		class MessageBoxA
			def call(args)
				System.puts("[MessageBox] #{args[2]}: #{args[1]}") rescue nil
				1 # IDOK
			end
		end
		class MessageBox < MessageBoxA; end
		class MessageBoxW < MessageBoxA; end

		class WindowDone
			def call(args); 1; end
		end
		%w[SetWindowPos MoveWindow ShowWindow UpdateWindow SetForegroundWindow
		   SetWindowTextA SetWindowTextW SetWindowText SetWindowLongA SetWindowLong
		   SetWindowLongW SetActiveWindow SetFocus].each do |name|
			const_set(name, Class.new(WindowDone)) unless const_defined?(name)
		end

		class GetWindowLongA
			def call(args); 0; end
		end
		class GetWindowLong < GetWindowLongA; end
		class GetWindowLongW < GetWindowLongA; end
	end

	# ------------------------------------------------------------------ Kernel32
	module Kernel32
		def self.write_cstr(dst, text, max_len = nil)
			return 0 unless dst.is_a?(String)
			s = text.to_s
			limit = max_len.is_a?(Integer) && max_len > 0 ? (max_len - 1) : (dst.length - 1)
			limit = dst.length - 1 if limit >= dst.length
			limit = 0 if limit < 0
			out = s[0, limit] || ""
			memcpy_string(dst, out)
			dst.setbyte(out.length, 0) if out.length < dst.length
			out.length
		end

		def self.read_ini(path, section, key)
			return nil unless path.is_a?(String) && !path.empty?
			p = path.tr('\\', '/')
			return nil unless File.file?(p)
			sec_want = section.to_s.strip.downcase
			key_want = key.to_s.strip.downcase
			cur_sec = ""
			File.open(p, 'rb') do |f|
				f.each_line do |line|
					l = line.strip
					next if l.empty? || l[0, 1] == ';' || l[0, 1] == '#'
					if l[0, 1] == '[' && l[-1, 1] == ']'
						cur_sec = l[1..-2].strip.downcase
					elsif cur_sec == sec_want && (eq = l.index('='))
						k = l[0, eq].strip.downcase
						if k == key_want
							return l[(eq + 1)..-1].to_s.strip
						end
					end
				end
			end
			nil
		rescue Exception
			nil
		end

		def self.tick_ms
			if defined?(Process) && Process.respond_to?(:clock_gettime)
				(Process.clock_gettime(Process::CLOCK_MONOTONIC) * 1000).to_i & 0x7FFFFFFF
			else
				(Time.now.to_f * 1000).to_i & 0x7FFFFFFF
			end
		end

		class GetPrivateProfileStringA
			def call(args)
				sec, key, default_val, buf, size, filename = args[0], args[1], args[2], args[3], args[4], args[5]
				val = Kernel32.read_ini(filename, sec, key)
				val = default_val.to_s if val.nil?
				Kernel32.write_cstr(buf, val, size)
			end
		end
		class GetPrivateProfileString < GetPrivateProfileStringA; end
		class GetPrivateProfileStringW < GetPrivateProfileStringA; end

		class GetPrivateProfileIntA
			def call(args)
				sec, key, default_val, filename = args[0], args[1], args[2], args[3]
				val = Kernel32.read_ini(filename, sec, key)
				val.nil? ? default_val.to_i : val.to_i
			end
		end
		class GetPrivateProfileInt < GetPrivateProfileIntA; end
		class GetPrivateProfileIntW < GetPrivateProfileIntA; end

		class WritePrivateProfileStringA
			def call(args)
				sec, key, val, filename = args[0], args[1], args[2], args[3]
				return 0 unless filename.is_a?(String) && !filename.empty?
				p = filename.tr('\\', '/')
				lines = File.file?(p) ? File.read(p).split(/\r?\n/, -1) : []
				sec_hdr = "[#{sec}]"
				sec_low = sec.to_s.strip.downcase
				key_low = key.to_s.strip.downcase
				in_sec = false
				found_sec = false
				written = false
				out = []
				lines.each do |l|
					st = l.strip
					if st[0, 1] == '[' && st[-1, 1] == ']'
						if in_sec && !written
							out << "#{key}=#{val}"
							written = true
						end
						in_sec = (st[1..-2].strip.downcase == sec_low)
						found_sec = true if in_sec
						out << l
					elsif in_sec && (eq = st.index('=')) && st[0, eq].strip.downcase == key_low
						out << "#{key}=#{val}" unless val.nil?
						written = true
					else
						out << l
					end
				end
				if !written
					out << sec_hdr unless found_sec
					out << "#{key}=#{val}" unless val.nil?
				end
				File.open(p, 'wb') { |f| f.write(out.join("\r\n") + "\r\n") }
				1
			rescue Exception
				0
			end
		end
		class WritePrivateProfileString < WritePrivateProfileStringA; end
		class WritePrivateProfileStringW < WritePrivateProfileStringA; end

		class GetTickCount
			def call(args); Kernel32.tick_ms; end
		end
		class GetTickCount64 < GetTickCount; end

		class Sleep
			def call(args)
				ms = args[0].to_i
				Kernel.sleep(ms / 1000.0) if ms > 0 && ms <= 10_000
				0
			end
		end

		class GetFileAttributesA
			def call(args)
				p = args[0]
				return -1 unless p.is_a?(String) && !p.empty?
				p = p.tr('\\', '/')
				return 0x10 if File.directory?(p)
				return 0x20 if File.file?(p)
				-1 # INVALID_FILE_ATTRIBUTES (0xFFFFFFFF)
			end
		end
		class GetFileAttributes < GetFileAttributesA; end
		class GetFileAttributesW < GetFileAttributesA; end

		class CreateDirectoryA
			def call(args)
				p = args[0]
				return 0 unless p.is_a?(String) && !p.empty?
				p = p.tr('\\', '/')
				return 1 if File.directory?(p)
				Dir.mkdir(p)
				1
			rescue Exception
				0
			end
		end
		class CreateDirectory < CreateDirectoryA; end
		class CreateDirectoryW < CreateDirectoryA; end

		class GetCurrentDirectoryA
			def call(args)
				Kernel32.write_cstr(args[1], Dir.pwd, args[0])
			end
		end
		class GetCurrentDirectory < GetCurrentDirectoryA; end
		class GetCurrentDirectoryW < GetCurrentDirectoryA; end

		class GetModuleFileNameA
			def call(args)
				Kernel32.write_cstr(args[1], File.join(Dir.pwd, 'Game.exe'), args[2])
			end
		end
		class GetModuleFileName < GetModuleFileNameA; end
		class GetModuleFileNameW < GetModuleFileNameA; end

		class GetUserDefaultLangID
			def call(args)
				lang = (ENV['ESSENTIA_LANG'] || ENV['LANG'] || '').downcase
				return 0x0C0A if lang[0, 2] == 'es'
				return 0x040C if lang[0, 2] == 'fr'
				return 0x0407 if lang[0, 2] == 'de'
				return 0x0410 if lang[0, 2] == 'it'
				return 0x0416 if lang[0, 2] == 'pt'
				return 0x0411 if lang[0, 2] == 'ja'
				0x0409 # en-US
			end
		end
		class GetUserDefaultUILanguage < GetUserDefaultLangID; end
		class GetSystemDefaultLangID < GetUserDefaultLangID; end

		class MultiByteToWideChar
			def call(args)
				src = args[2].to_s
				dst = args[4]
				max_chars = args[5].to_i
				wide = src.unpack('C*').pack('v*') + "\0\0"
				return wide.length / 2 if max_chars <= 0 || !dst.is_a?(String)
				bytes = wide[0, max_chars * 2] || ""
				memcpy_string(dst, bytes)
				bytes.length / 2
			rescue Exception
				0
			end
		end

		class WideCharToMultiByte
			def call(args)
				src = args[2].to_s
				dst = args[4]
				max_bytes = args[5].to_i
				chars = []
				src.unpack('v*').each do |c|
					break if c == 0
					chars << (c & 0xFF)
				end
				out = chars.pack('C*')
				return out.length + 1 if max_bytes <= 0 || !dst.is_a?(String)
				Kernel32.write_cstr(dst, out, max_bytes)
			rescue Exception
				0
			end
		end

		class RtlMoveMemory
			def call(args)
				dst, src, len = args[0], args[1], args[2].to_i
				if dst.is_a?(String) && src.is_a?(String) && len > 0
					n = [len, dst.length, src.length].min
					i = 0
					while i < n
						dst.setbyte(i, src.getbyte(i))
						i += 1
					end
				end
				0
			rescue Exception
				0
			end
		end

		class GetLastError
			def call(args); 0; end
		end
	end

	# ------------------------------------------------------------------ Shell32
	module Shell32
		class SHGetFolderPathA
			def call(args)
				# args: hwnd, csidl, hToken, dwFlags, pszPath
				buf = args[4]
				dir = ENV['ESSENTIA_DATA_DIR'].to_s
				dir = System.data_directory if dir.empty? && defined?(System) && System.respond_to?(:data_directory)
				dir = Dir.pwd if dir.nil? || dir.empty?
				Kernel32.write_cstr(buf, dir)
				0 # S_OK
			end
		end
		class SHGetFolderPath < SHGetFolderPathA; end
		class SHGetFolderPathW < SHGetFolderPathA; end

		class SHGetSpecialFolderPathA
			def call(args)
				# args: hwnd, pszPath, csidl, fCreate
				buf = args[1]
				dir = ENV['ESSENTIA_DATA_DIR'].to_s
				dir = System.data_directory if dir.empty? && defined?(System) && System.respond_to?(:data_directory)
				dir = Dir.pwd if dir.nil? || dir.empty?
				Kernel32.write_cstr(buf, dir)
				1 # TRUE
			end
		end
		class SHGetSpecialFolderPath < SHGetSpecialFolderPathA; end
		class SHGetSpecialFolderPathW < SHGetSpecialFolderPathA; end

		class ShellExecuteA
			def call(args); 42; end # > 32 = success
		end
		class ShellExecute < ShellExecuteA; end
		class ShellExecuteW < ShellExecuteA; end
	end

	# ------------------------------------------------------------------ Gdi32
	module Gdi32
		class FontDone
			def call(args); 1; end
		end
		%w[AddFontResource AddFontResourceA AddFontResourceW
		   AddFontResourceEx AddFontResourceExA AddFontResourceExW
		   RemoveFontResource RemoveFontResourceA RemoveFontResourceW].each do |name|
			const_set(name, Class.new(FontDone)) unless const_defined?(name)
		end
	end

	# ------------------------------------------------------------------ Winmm
	module Winmm
		class TimeGetTime
			def call(args); Kernel32.tick_ms; end
		end
	end
end

def kappatalize(s)
	# (Essentia: s[0, 1] works the same in Ruby 1.8, where s[0] is a number)
	out = s.to_s.dup
	out[0, 1] = out[0, 1].upcase unless out.empty?
	return out
end

class Win32API
	NATIVE_ON_WINDOWS = true unless const_defined?("NATIVE_ON_WINDOWS")
	TOLERATE_ERRORS = true unless const_defined?("TOLERATE_ERRORS")
	LOG_NATIVE = false unless const_defined?("LOG_NATIVE")

	alias_method :mkxp_native_initialize, :initialize unless method_defined?(:mkxp_native_initialize)
	def initialize(dll, func, *args)
		@dll = dll
		@func = func
		@called = false

		# Case-insensitive DLL normalization ("C:\\Windows\\System32\\USER32.DLL", "Kernel32.dll", "shell32" -> "User32", "Kernel32", "Shell32")
		dll_base = dll.to_s.sub(/\A.*[\/\\]/, '').sub(/\.dll\z/i, '').downcase
		dll_clean = kappatalize(dll_base)
		func_clean = kappatalize(func.to_s)
		const_ok = /\A[A-Z][A-Za-z0-9_]*\z/

		if !System.is_windows? or !NATIVE_ON_WINDOWS
			if dll_clean =~ const_ok && Win32API_Impl.const_defined?(dll_clean)
				dll_impl = Win32API_Impl.const_get(dll_clean)
				if func_clean =~ const_ok && dll_impl.const_defined?(func_clean)
					@mkxp_wrap_impl = dll_impl.const_get(func_clean).new
					return
				end
			end
		end

		@mkxp_native_available = false
		begin
			mkxp_native_initialize(@dll, @func, *args)
			@mkxp_native_available = true
			return
		rescue
		end

	end

	alias_method :mkxp_native_call, :call unless method_defined?(:mkxp_native_call)
	def call(*args)
		if @mkxp_wrap_impl
			return @mkxp_wrap_impl.call(args)
		end

		if @mkxp_native_available
			if LOG_NATIVE
				System.puts("[Win32API] [#{@dll}:#{@func}] #{args.to_s}")
			end
			return mkxp_native_call(*args)
		end

		if TOLERATE_ERRORS
			System.puts("[Win32API] [#{@dll}:#{@func}] #{args.to_s}") if !@called
			@called = true
			return 0
		else
			raise RuntimeError, "[Win32API] [#{@dll}:#{@func}] #{args.to_s}"
		end
	end
end
