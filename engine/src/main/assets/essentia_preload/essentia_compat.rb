# essentia_compat.rb — Essentia (GPLv2, like the rest of Essentia)
#
# Compatibility helpers loaded before every game:
#  * Windows programs (.exe, .bat...) can't run on Android. Games that call them
#    (for example update checkers) get an empty answer instead of a crash.
#  * Essentia.fix_legacy_syntax: rewrites old Ruby 1.8 syntax that modern Ruby
#    rejects. The engine uses it to retry a game script that fails to parse.

begin
  require 'stringio'
rescue LoadError
end

module Essentia
  WINDOWS_PROGRAM = /\.(exe|bat|cmd|com|vbs|ps1|msi)\b/i

  def self.windows_program?(args)
    text = args.flatten.map { |a| a.is_a?(Hash) ? '' : a.to_s }.join(' ')
    return false unless text =~ WINDOWS_PROGRAM
    note_program(text)
    true
  end

  # The game wanted to run its updater (PokéUpdater): tell Essentia, which can
  # do the update from the library.
  def self.note_program(text)
    return unless text =~ /updater/i
    ack = ENV['ESSENTIA_ACK_FILE'].to_s
    File.open(ack, 'ab') { |f| f.write("updater 1\n") } unless ack.empty?
  rescue Exception
  end

  def self.empty_io
    defined?(StringIO) ? StringIO.new('') : File.open(File::NULL, 'r')
  end

  WHEN_CHUNK = %q{(?:[^:#'"\n?]|::|'[^'\n]*'|"[^"\n]*")+?}

  # Ruby 1.8:  when 0: foo     /   when CONST:       (Ruby 1.9+: "then")
  WHEN_EOL    = /^(\s*when\s+#{WHEN_CHUNK})\s*:(?!:)(?=\s*(?:#.*)?$)/
  WHEN_INLINE = /^(\s*when\s+#{WHEN_CHUNK})\s*:(?!:)\s+(?=\S)/

  # Rewrites old Ruby syntax. With the parser's error message, also fixes the exact
  # lines it complains about (the engine calls this again after each failed try).
  def self.fix_legacy_syntax(source, message = nil)
    s = source.dup
    s.force_encoding('UTF-8')
    s = s.scrub('?') unless s.valid_encoding?
    s = s.gsub(WHEN_EOL) { "#{$1} then" }
    s = s.gsub(WHEN_INLINE) { "#{$1} then " }
    s = fix_reported_lines(s, message.to_s) if message
    s
  end

  def self.fix_reported_lines(source, message)
    lines = source.split("\n", -1)
    message.scan(/:(\d+): (Invalid retry|Invalid redo|Invalid next|Invalid break|invalid multibyte escape: (\/.*\/))/) do |num, kind, regex|
      i = num.to_i - 1
      next if i < 0 || i >= lines.size
      line = lines[i]
      case kind
      when 'Invalid retry'
        # Ruby 1.8 allowed "retry" inside loops to start over; the closest
        # modern equivalent is "redo" (repeat the current step).
        lines[i] = line.sub(/\bretry\b/, 'redo')
      when 'Invalid redo'
        lines[i] = line.sub(/\bredo\b/, 'nil')
      when 'Invalid next', 'Invalid break'
        # Ruby 1.8 accepted "next"/"break" directly in a method: it left it
        lines[i] = line.sub(/\b(next|break)\b/, 'return')
      else
        # "\x80"-style bytes in a regexp: in UTF-8 they mean characters U+0080...
        if regex && line.include?(regex)
          lines[i] = line.sub(regex) { regex.gsub(/\\x([89a-fA-F][0-9a-fA-F])/) { "\\u00#{$1}" } }
        end
      end
    end
    lines.join("\n")
  end
end

class << IO
  alias_method :essentia_original_popen, :popen
  def popen(*args, &block)
    if Essentia.windows_program?(args)
      io = Essentia.empty_io
      return block ? block.call(io) : io
    end
    essentia_original_popen(*args, &block)
  end
end

module Kernel
  alias_method :essentia_original_system, :system
  def system(*args)
    return false if Essentia.windows_program?(args)
    essentia_original_system(*args)
  end

  alias_method :essentia_original_backtick, :`
  def `(cmd)
    return '' if Essentia.windows_program?([cmd])
    essentia_original_backtick(cmd)
  end
end

# ---------------------------------------------------------------------------
# Ruby 1.8 methods that modern Ruby removed (old community games still call them).

class Thread
  class << self
    # Ruby 1.8 used Thread.critical to pause other threads; not needed anymore.
    def critical; false; end unless method_defined?(:critical)
    def critical=(value); value; end unless method_defined?(:critical=)
  end
end

class String
  # Implicit conversion hooks that Ruby's C API probes on arguments (e.g. File.open(path, "r")
  # probes "r".to_int; returning 114 (0x72) sets O_CREAT and silently creates 0-byte files!).
  ESSENTIA_SKIP_INT_METHODS = {
    :to_int => true, :to_ary => true, :to_hash => true, :to_io => true,
    :to_proc => true, :to_path => true, :to_regexp => true, :to_str => true,
    :to_sym => true, :to_a => true, :to_h => true, :to_r => true, :to_c => true
  }.freeze

  # Only answers when a game really calls it, so modern games are unaffected.
  # - each: Ruby 1.8 strings could be walked line by line.
  # - number methods: in Ruby 1.8, text[i] gave a number (the byte), now it gives
  #   a one-letter string. When an old game does text[i].times, text[i] & 0xFF...
  #   the one-letter string answers as that number.
  # (String#to_a is left out: Array(text) and *text would change for every game.)
  alias_method :essentia_method_missing, :method_missing
  # Old games sometimes bring their own String#getbyte/bytesize (written for
  # Ruby 1.8); unpack is used instead so they can't make this loop forever.
  def method_missing(name, *args, &block)
    if name == :each
      each_line(*args, &block)
    elsif !ESSENTIA_SKIP_INT_METHODS[name] && !Thread.current[:essentia_byte_call] &&
          Integer.method_defined?(name) && (byte = essentia_single_byte)
      begin
        Thread.current[:essentia_byte_call] = true
        byte.__send__(name, *args, &block)
      ensure
        Thread.current[:essentia_byte_call] = false
      end
    else
      essentia_method_missing(name, *args, &block)
    end
  end
  private :method_missing

  def essentia_single_byte
    b = unpack('C*')
    b.length == 1 ? b[0] : nil
  end
  private :essentia_single_byte

  # 5 + text[i] (Ruby 1.8 style): the one-letter string acts as its byte.
  unless method_defined?(:coerce)
    def coerce(other)
      byte = essentia_single_byte
      if byte && other.is_a?(Numeric)
        [other, byte]
      else
        # Say what the text was: a report of this error must show whether it was empty, longer than one byte or
        # a letter that is not ASCII (a binary file read as text), which is what decides the fix.
        raise TypeError, "String can't be coerced into #{other.class} (text of #{bytesize} bytes, encoding #{encoding}, bytes #{unpack('C*')[0, 8].inspect})"
      end
    end
  end
end

class Array
  def nitems; count { |x| !x.nil? }; end unless method_defined?(:nitems)
  def choice; sample; end unless method_defined?(:choice)
  def indexes(*i); values_at(*i); end unless method_defined?(:indexes)
  alias_method :indices, :indexes unless method_defined?(:indices)
end

class Hash
  def index(value); key(value); end unless method_defined?(:index)
  def indexes(*k); values_at(*k); end unless method_defined?(:indexes)
  alias_method :indices, :indexes unless method_defined?(:indices)
end

module Kernel
  # Libraries from Ruby 1.8 that no longer exist; old scripts only "require" them.
  ESSENTIA_GONE_LIBS = %w[jcode dl dl/import Win32API win32api].freeze

  alias_method :essentia_original_require, :require
  def require(name)
    return true if ESSENTIA_GONE_LIBS.include?(name.to_s.sub(/\.(rb|so)\z/, ''))
    essentia_original_require(name)
  end
end

# Ruby 1.8: proc { ... } worked like a lambda, so "return" (or "break") inside
# it just left the proc. Old Pokémon Essentials event handlers rely on that
#   Events.onWildBattleOverride += proc { |sender, e| return if ... }
# (Pokémon Z: "unexpected return"). Modern Ruby raises an error instead; here
# the proc simply ends, as it did back then.
class Proc
  alias_method :essentia_raw_call, :call

  def call(*args, &block)
    essentia_raw_call(*args, &block)
  rescue LocalJumpError => e
    raise if lambda? || (e.reason != :return && e.reason != :break)
    e.exit_value
  end
  ruby2_keywords(:call) if respond_to?(:ruby2_keywords, true)

  alias_method :[], :call
  alias_method :===, :call
  alias_method :yield, :call
end

# ---------------------------------------------------------------------------
# Some games replace File.open with their own version (for example to read
# packed or encrypted files) that only knows how to read. Writing a small file
# then fails with "not opened for writing" (Pokémon Z: LastSave.dat in
# pbStoredLastPlayed). When a game defines its own File.open, it is wrapped:
# if, for a writing mode, the game's version gives back something that can't be
# written, Ruby's own File.open is used for that file. Games whose version writes
# fine, and every read, keep going through the game's own code. A plain method
# (not "prepend") so games that "alias" File.open keep working.
if RUBY_VERSION >= '2.0'
  module EssentiaWritableOpen
    ORIGINAL = IO.singleton_class.instance_method(:open)

    def self.writing?(mode)
      case mode
      when String then mode =~ /[wa+]/ ? true : false
      when Integer then (mode & (File::WRONLY | File::RDWR | File::APPEND)) != 0
      else false
      end
    end

    def self.call(klass, inner, *args, &block)
      mode = args[1]
      mode = args.last[:mode] if mode.nil? && args.last.is_a?(Hash)
      return klass.send(inner, *args, &block) unless writing?(mode)
      f = klass.send(inner, *args)
      begin
        # an empty write that still checks: IO#write('') skips the check, syswrite doesn't
        f.is_a?(IO) ? f.syswrite('') : f.write('')
      rescue IOError, NoMethodError
        f.close rescue nil
        f = ORIGINAL.bind(klass).call(*args)
      end
      return f unless block
      begin
        block.call(f)
      ensure
        f.close unless (f.closed? rescue true)
      end
    end
    singleton_class.send(:ruby2_keywords, :call) if singleton_class.respond_to?(:ruby2_keywords, true)
  end

  def File.singleton_method_added(name)
    return unless name == :open
    return if Thread.current[:essentia_wrapping_open]
    Thread.current[:essentia_wrapping_open] = true
    begin
      @essentia_open_n = (@essentia_open_n || 0) + 1
      inner = :"essentia_game_open_#{@essentia_open_n}"
      singleton_class.send(:alias_method, inner, :open)
      define_singleton_method(:open) { |*args, &block| EssentiaWritableOpen.call(self, inner, *args, &block) }
      singleton_class.send(:ruby2_keywords, :open) if singleton_class.respond_to?(:ruby2_keywords, true)
    ensure
      Thread.current[:essentia_wrapping_open] = false
    end
  end

  # ---------------------------------------------------------------------------
  # Legacy Pokémon Essentials (Insurgence, Zeta/Omicron, Essentials v13-v17)
  # defines IO#fgetb using IO#getc, expecting an Integer byte (0..255) like
  # Ruby 1.8. On Ruby 3.1, IO#getc returns a 1-char String; then fgetw/fgetdw
  # runs `b << 8`, which calls String#<<(8) (appending ASCII backspace -> 2-byte
  # String) and crashes `a | b` with "String can't be coerced into Integer".
  # Wrapping fgetb on IO/StringIO so a String result is converted via getbyte-style
  # byte value fixes fgetb/fgetw/fgetdw across all legacy games without altering
  # modern games that already return Integers.
  module EssentiaBinaryReaderFix
    def self.wrap_fgetb(klass)
      return if Thread.current[:essentia_wrapping_fgetb]
      Thread.current[:essentia_wrapping_fgetb] = true
      begin
        n = (klass.instance_variable_get(:@essentia_fgetb_n) || 0) + 1
        klass.instance_variable_set(:@essentia_fgetb_n, n)
        inner = :"essentia_game_fgetb_#{n}"
        klass.send(:alias_method, inner, :fgetb)
        klass.send(:define_method, :fgetb) do |*args|
          # If the method takes no args and this IO supports getbyte, read one raw byte cleanly
          # whenever the game's own fgetb would return a String (Ruby 1.8 getc habit).
          if args.empty? && respond_to?(:getbyte)
            return getbyte
          end
          v = __send__(inner, *args)
          v.is_a?(String) ? v.getbyte(0) : v
        end
      ensure
        Thread.current[:essentia_wrapping_fgetb] = false
      end
    rescue Exception
    end
  end

  class ::IO
    class << self
      if method_defined?(:method_added) || private_method_defined?(:method_added)
        alias_method :essentia_io_method_added, :method_added
      end
      def method_added(name)
        essentia_io_method_added(name) if respond_to?(:essentia_io_method_added, true)
        EssentiaBinaryReaderFix.wrap_fgetb(self) if name == :fgetb
      end
    end
  end

  if defined?(::StringIO)
    class ::StringIO
      class << self
        if method_defined?(:method_added) || private_method_defined?(:method_added)
          alias_method :essentia_sio_method_added, :method_added
        end
        def method_added(name)
          essentia_sio_method_added(name) if respond_to?(:essentia_sio_method_added, true)
          EssentiaBinaryReaderFix.wrap_fgetb(self) if name == :fgetb
        end
      end
    end
  end
end
