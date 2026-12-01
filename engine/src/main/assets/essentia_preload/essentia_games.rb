# essentia_games.rb — Essentia (GPLv2, like the rest of Essentia)
#
# Fixes for things many RPG Maker / Pokémon Essentials games do that only work
# on a Windows PC. Loaded for every game, with both Ruby engines.
#
#  * Old Pokémon Essentials (up to v16, e.g. Pokémon Z) resizes its window with
#    Windows calls ("Sprite_Resizer") and shows its 512x384 picture inside the
#    640x480 RPG Maker XP screen. Here the screen simply takes the game's size,
#    and the window-size options of those games do nothing (the phone decides).
#  * Those games also take screenshots (for battle transitions) with a Windows
#    DLL; the engine's own screenshot is used instead.

module EssentiaGames
  @frame = 0

  class << self
    def graphics_meta
      class << Graphics; self; end
    end

    # The size the game is made for (what its own Graphics.width says)
    def game_size
      w = h = 0
      begin
        w = Graphics.send(:class_variable_get, :@@width).to_i
        h = Graphics.send(:class_variable_get, :@@height).to_i
      rescue Exception
      end
      if w <= 0 || h <= 0
        w = Object.const_defined?(:DEFAULTSCREENWIDTH) ? Object.const_get(:DEFAULTSCREENWIDTH).to_i : 0
        h = Object.const_defined?(:DEFAULTSCREENHEIGHT) ? Object.const_get(:DEFAULTSCREENHEIGHT).to_i : 0
      end
      return nil if w <= 0 || h <= 0
      [w, h]
    rescue Exception
      nil
    end

    def old_resizer?
      [:pbSetResizeFactor2, :pbSetResizeFactor, :pbConfigureWindowedScreen].any? do |m|
        Object.private_method_defined?(m) || Object.method_defined?(m)
      end
    end

    # Screen at the game's own size, no zoom, no offsets
    def normal_size
      return if @resizing
      @resizing = true
      $ResizeFactor = 1.0
      $ResizeFactorMul = 100
      $ResizeOffsetX = 0
      $ResizeOffsetY = 0
      $ResizeFactorSet = true
      size = game_size
      set_size(size[0], size[1]) if size
    rescue Exception
    ensure
      @resizing = false
    end

    def set_size(w, h)
      if defined?(EssentiaWide) && EssentiaWide.respond_to?(:base=)
        return if EssentiaWide.base == [w, h] && Graphics.essentia_raw_width == EssentiaWide.wide_w
        EssentiaWide.base = [w, h]
        Graphics.essentia_raw_resize_screen(*EssentiaWide.wide_size)
      else
        return if Graphics.essentia_native_width == w && Graphics.essentia_native_height == h
        Graphics.essentia_native_resize_screen(w, h)
      end
    rescue Exception
    end

    # The old window-size functions are replaced (once the game has defined them)
    def tame_resizer
      return if @taming || !old_resizer?
      current = Object.instance_method(:pbSetResizeFactor2) rescue nil
      return if current && @mine && current == @mine
      @taming = true
      Object.class_eval do
        def pbSetResizeFactor(*args); EssentiaGames.normal_size; end
        def pbSetResizeFactor2(*args); EssentiaGames.normal_size; end
        def pbConfigureFullScreen(*args); EssentiaGames.normal_size; end
        def pbConfigureWindowedScreen(*args); EssentiaGames.normal_size; end
        private :pbSetResizeFactor, :pbSetResizeFactor2, :pbConfigureFullScreen, :pbConfigureWindowedScreen
      end
      @mine = Object.instance_method(:pbSetResizeFactor2)
      @taming = false
      normal_size
    rescue Exception
    ensure
      @taming = false
    end

    # The engine's screenshot stays (the game may replace it with a DLL one)
    def keep_snapshot
      meta = graphics_meta
      return unless meta.method_defined?(:essentia_native_snap)
      current = meta.instance_method(:snap_to_bitmap) rescue nil
      return if current && @snap && current == @snap
      meta.send(:define_method, :snap_to_bitmap) { |*a| essentia_native_snap(*a) }
      @snap = meta.instance_method(:snap_to_bitmap)
    rescue Exception
    end

    # Some games synchronously check the internet before showing their load menu.
    # Leave automatic version checks to Essentia; manual online features stay intact.
    def tame_version_check
      return if @version_wrapping
      current = Object.instance_method(:pbCheckVersionOnLoad) rescue nil
      return unless current
      return if @version_check && current == @version_check
      @version_wrapping = true
      Object.send(:define_method, :pbCheckVersionOnLoad) do |*args|
        ack = ENV['ESSENTIA_ACK_FILE'].to_s
        File.open(ack, 'ab') { |f| f.write("updater 1\n") } unless ack.empty?
        nil
      end
      Object.send(:private, :pbCheckVersionOnLoad)
      @version_check = Object.instance_method(:pbCheckVersionOnLoad)
    rescue Exception
    ensure
      @version_wrapping = false
    end

    # Some old Essentials games (Insurgence) leave the screen at RPG Maker XP's 640x480 and draw their 512x384
    # picture in a corner of it. When the game says it is 512x384 and the screen is still 640x480, the
    # screen takes the game's size, so the picture fills the display.
    def fix_default_size
      return if @resizing || @default_fixed
      return unless Object.const_defined?(:DEFAULTSCREENWIDTH) && Object.const_defined?(:DEFAULTSCREENHEIGHT)
      w = Object.const_get(:DEFAULTSCREENWIDTH).to_i
      h = Object.const_get(:DEFAULTSCREENHEIGHT).to_i
      return if w <= 0 || h <= 0 || w >= 640 || h >= 480
      return unless Graphics.essentia_native_width == 640 && Graphics.essentia_native_height == 480
      @resizing = true
      @default_fixed = true
      set_size(w, h)
    rescue Exception
    ensure
      @resizing = false
    end

    # Pokémon Z saves "which slot was last played" with File.open(..., 'w') and the write fails ("not opened for
    # writing"). The same file is written with File.new, which does not go through whatever File.open the game
    # has; it only remembers a convenience, so a failure to write is not allowed to stop the game.
    def tame_last_played
      return if @taming_last
      @taming_last = true
      Object.class_eval do
        def pbStoredLastPlayed(savenum, auto)
          f = File.new("LastSave.dat", "w")
          begin
            f.write("#{savenum}\n#{auto}")
          ensure
            f.close
          end
          nil
        rescue Exception
          nil
        end
      end
    rescue Exception
    ensure
      @taming_last = false
    end

    def tick
      @frame += 1
      idle_gc_tick if RUBY_VERSION < '1.9' && ENV['ESSENTIA_IDLE_GC'] == '1'
      return unless @frame <= 2 || (@frame % 60).zero?
      unless ENV['ESSENTIA_PURE_RMXP'] == '1'
        fix_default_size
        tame_resizer
        tame_version_check
      end
      keep_snapshot
    end

    # Free memory quietly while the player stands still on Ruby 1.8, reducing multi-second GC pauses on map changes.
    def idle_gc_tick
      @idle_frames ||= 0
      @last_gc_at ||= Time.now
      busy = false
      if defined?(Input)
        busy = true if (Input.dir4 != 0 rescue false)
        busy = true if (Input.press?(Input::C) || Input.press?(Input::B) rescue false)
      end
      if !busy && defined?($game_player) && $game_player
        busy = true if ($game_player.moving? rescue false)
      end
      if !busy && defined?($game_temp) && $game_temp
        busy = true if (($game_temp.in_battle || $game_temp.message_window_showing || $game_temp.player_transferring) rescue false)
      end
      if busy
        @idle_frames = 0
      else
        @idle_frames += 1
        if @idle_frames >= 180 && (Time.now - @last_gc_at) >= 20
          @idle_frames = 0
          @last_gc_at = Time.now
          GC.start
        end
      end
    rescue Exception
    end
  end
end

module Graphics
  class << self
    alias_method :essentia_native_width, :width
    alias_method :essentia_native_height, :height
    alias_method :essentia_native_resize_screen, :resize_screen if method_defined?(:resize_screen)
    alias_method :essentia_native_snap, :snap_to_bitmap if method_defined?(:snap_to_bitmap)

    alias_method :essentia_games_original_update, :update
    def update(*args)
      essentia_games_original_update(*args)
      EssentiaGames.tick
    end
  end
end

# The game's scripts define the old resizer while loading, before the first
# frame: replace it right when it appears.
class << Object
  if method_defined?(:method_added) || private_method_defined?(:method_added)
    alias_method :essentia_games_method_added, :method_added
  end
  def method_added(name)
    essentia_games_method_added(name) if respond_to?(:essentia_games_method_added, true)
    EssentiaGames.tame_resizer if name.to_s == 'pbConfigureWindowedScreen'
    EssentiaGames.tame_version_check if name.to_s == 'pbCheckVersionOnLoad'
    EssentiaGames.tame_last_played if name.to_s == 'pbStoredLastPlayed'
  end
end

# RPG Maker XP's Ruby (1.8.1) let a script define a class again with another
# parent class: the new class simply replaced the old one. Newer Ruby stops
# with "superclass mismatch" (Pokémon Cristal: BerryPlantSprite, GS Vitro:
# DarknessSprite). Every "class X < Y" gets a tiny check in front, on the same
# line, that does what the old Ruby did.
module Essentia
  RECLASS = /^([ \t]*)class[ \t]+([A-Z]\w*)[ \t]*<[ \t]*([A-Z][\w:]*)(?=[ \t]*(?:#|;|\r?$))/n
  MISMATCH = /superclass mismatch for class ([A-Z]\w*)/

  def self.prepare_script(src)
    return src unless src.is_a?(String) && src.index('class ')
    # bytes, not characters: a script may have text that isn't valid UTF-8
    # (old comments in Latin-1), and modern Ruby refuses to search those
    enc = src.respond_to?(:encoding) ? src.encoding : nil
    bin = enc ? src.dup.force_encoding('BINARY') : src
    out = bin.gsub(RECLASS) { "#{$1}Essentia.reclass(self, :#{$2}, #{$3}); class #{$2} < #{$3}" }
    enc ? out.force_encoding(enc) : out
  rescue Exception
    src
  end

  # scope: where the class is being defined (a module or class body, or the
  # top level)
  def self.reclass(scope, name, parent = nil)
    scope, name, parent = Object, scope, name if parent.nil?
    owner = scope.is_a?(Module) ? scope : Object
    here = RUBY_VERSION < '1.9' ? owner.const_defined?(name.to_s) : owner.const_defined?(name, false)
    return unless here
    k = owner.const_get(name)
    return unless k.is_a?(Class) && parent.is_a?(Class)
    owner.send(:remove_const, name) if k.superclass != parent
  rescue Exception
  end

  # Called by the engine when a script section stops with an error: returns
  # the part of the script still to run (same line numbers) when the error is
  # one the old Ruby didn't have, or nil. A class defined again with another
  # parent ("superclass mismatch") that the check above couldn't see (written
  # inside other code, or with an unusual layout) ends up here.
  def self.retry_after_error(src, exc)
    return nil unless src.is_a?(String) && exc.is_a?(TypeError)
    return nil unless exc.message.to_s =~ MISMATCH
    name = $1
    where = (exc.backtrace || []).find { |l| l.to_s =~ /:\d+/ }.to_s
    return nil unless where =~ /:(\d+)(?::in |\z)/
    line = $1.to_i
    return nil if line < 1
    enc = src.respond_to?(:encoding) ? src.encoding : nil
    bin = enc ? src.dup.force_encoding('BINARY') : src
    lines = bin.split(/\n/, -1)
    return nil if line > lines.length
    # the error may point a line or two below "class X <" (parent on its own line)
    start = line
    (0..3).each do |back|
      l = line - back
      break if l < 1
      if lines[l - 1] =~ /^[ \t]*class[ \t]+#{name}\b/n
        start = l
        break
      end
    end
    line = start
    rest = ("\n" * (line - 1)) + lines[line - 1..-1].join("\n")
    rest.force_encoding(enc) if enc
    # only when what's left is a complete piece of code (the class was at the
    # top level of the script)
    ok = catch(:essentia_parsed) do
      begin
        eval("throw :essentia_parsed, true\n" + rest, TOPLEVEL_BINDING)
      rescue SyntaxError
        false
      end
    end
    return nil unless ok == true
    Object.send(:remove_const, name) if Object.const_defined?(name)
    rest
  rescue Exception
    nil
  end
end

# ---------------------------------------------------------------------------
# Windows-style paths on Android/Linux (both Ruby 1.8 and Ruby 3.1):
# Many RPG Maker / Essentials scripts call Ruby's File.exist? / File.open /
# File.read / Dir.entries with backslashes ("Graphics\\Pictures\\icon.png")
# or Windows case mismatches ("Data/Custom.TXT" when disk has "Data/custom.txt").
# Fast path has zero overhead when the exact path already exists.
module EssentiaPaths
  @dir_cache = {}
  @cache_count = 0

  SYSTEM_PREFIXES = ['/system/', '/proc/', '/dev/', '/sys/', '/vendor/', '/apex/'].freeze

  def self.slash(p)
    return p unless p.is_a?(String)
    p.index('\\') ? p.tr('\\', '/') : p
  end

  def self.dir_map(dir)
    if @cache_count > 4096
      @dir_cache.clear
      @cache_count = 0
    end
    cached = @dir_cache[dir]
    return cached == false ? nil : cached unless cached.nil?
    unless File.essentia_raw_directory?(dir)
      @dir_cache[dir] = false
      @cache_count += 1
      return nil
    end
    map = {}
    Dir.essentia_raw_entries(dir).each do |e|
      next if e == '.' || e == '..'
      low = e.downcase
      map[low] = e unless map.key?(low)
    end
    @dir_cache[dir] = map
    @cache_count += 1
    map
  rescue Exception
    nil
  end

  def self.invalidate(path)
    return unless path.is_a?(String)
    dir = File.dirname(slash(path))
    @dir_cache.delete(dir)
  rescue Exception
  end

  # Resolves backslashes and case-insensitive segments on Linux/Android.
  # Fast path avoids walking ancestor segments whenever the parent folder already exists.
  def self.resolve(raw, create_parent = false)
    return raw unless raw.is_a?(String) && !raw.empty?
    p = slash(raw)
    return p if File.essentia_raw_exist?(p)
    if p[0, 1] == '/'
      SYSTEM_PREFIXES.each { |pref| return p if p[0, pref.length] == pref }
    end

    # Fast O(1) path: parent directory exists with exact casing -> single cached hash lookup
    parent = File.dirname(p)
    base = File.basename(p)
    if !base.empty? && base != '.' && base != '..' && File.essentia_raw_directory?(parent)
      map = dir_map(parent)
      hit = map ? map[base.downcase] : nil
      if hit
        return parent == '.' ? hit : (parent == '/' ? "/#{hit}" : "#{parent}/#{hit}")
      end
      return p
    end

    parts = p.split('/')
    return p if parts.empty?
    if p[0, 1] == '/'
      cur = '/'
      start_idx = 1
    else
      cur = '.'
      start_idx = 0
    end
    last_idx = parts.length - 1
    idx = start_idx
    while idx <= last_idx
      seg = parts[idx]
      if seg.empty? || seg == '.'
        idx += 1
        next
      end
      if seg == '..'
        cur = cur == '.' ? '..' : File.join(cur, '..')
        idx += 1
        next
      end
      cand = cur == '.' ? seg : (cur == '/' ? "/#{seg}" : "#{cur}/#{seg}")
      if File.essentia_raw_exist?(cand)
        cur = cand
      else
        map = dir_map(cur)
        hit = map ? map[seg.downcase] : nil
        if hit
          cur = cur == '.' ? hit : (cur == '/' ? "/#{hit}" : "#{cur}/#{hit}")
        elsif create_parent && idx == last_idx
          return cand
        else
          return p
        end
      end
      idx += 1
    end
    cur
  rescue Exception
    slash(raw)
  end

  def self.writing_mode?(args)
    m = args[0]
    if m.nil? && args.last.is_a?(Hash)
      m = args.last[:mode]
    end
    if m.is_a?(String)
      return (m =~ /[wa+]/) ? true : false
    elsif m.is_a?(Integer)
      return (m & (File::WRONLY | File::RDWR | File::APPEND)) != 0
    end
    false
  end
end

class << File
  alias_method :essentia_raw_exist?, :exist? unless method_defined?(:essentia_raw_exist?)
  alias_method :essentia_raw_exists?, :exists? if method_defined?(:exists?) && !method_defined?(:essentia_raw_exists?)
  alias_method :essentia_raw_file?, :file? unless method_defined?(:essentia_raw_file?)
  alias_method :essentia_raw_directory?, :directory? unless method_defined?(:essentia_raw_directory?)
  alias_method :essentia_raw_open, :open unless method_defined?(:essentia_raw_open)
  alias_method :essentia_raw_read, :read if method_defined?(:read) && !method_defined?(:essentia_raw_read)
  alias_method :essentia_raw_binread, :binread if method_defined?(:binread) && !method_defined?(:essentia_raw_binread)
  alias_method :essentia_raw_size, :size if method_defined?(:size) && !method_defined?(:essentia_raw_size)
  alias_method :essentia_raw_mtime, :mtime if method_defined?(:mtime) && !method_defined?(:essentia_raw_mtime)
  alias_method :essentia_raw_delete, :delete if method_defined?(:delete) && !method_defined?(:essentia_raw_delete)

  def exist?(path)
    return false unless path
    return true if essentia_raw_exist?(path)
    return false unless path.is_a?(String)
    r = EssentiaPaths.resolve(path, false)
    r != path && essentia_raw_exist?(r)
  end
  alias_method :exists?, :exist?

  def file?(path)
    return false unless path
    return true if essentia_raw_file?(path)
    return false unless path.is_a?(String)
    r = EssentiaPaths.resolve(path, false)
    r != path && essentia_raw_file?(r)
  end

  def directory?(path)
    return false unless path
    return true if essentia_raw_directory?(path)
    return false unless path.is_a?(String)
    r = EssentiaPaths.resolve(path, false)
    r != path && essentia_raw_directory?(r)
  end

  Thread.current[:essentia_wrapping_open] = true
  begin
    def open(path, *args, &block)
      writing = EssentiaPaths.writing_mode?(args)
      if path.is_a?(String)
        if writing
          fixed = path.index('\\') ? EssentiaPaths.resolve(path, true) : path
          EssentiaPaths.invalidate(fixed)
          return essentia_raw_open(fixed, *args, &block)
        end
        begin
          return essentia_raw_open(path, *args, &block)
        rescue Errno::ENOENT
          r = EssentiaPaths.resolve(path, false)
          raise if r == path
          return essentia_raw_open(r, *args, &block)
        end
      end
      essentia_raw_open(path, *args, &block)
    end
    ruby2_keywords(:open) if respond_to?(:ruby2_keywords, true)
  ensure
    Thread.current[:essentia_wrapping_open] = false
  end

  if method_defined?(:essentia_raw_read)
    def read(path, *args)
      begin
        return essentia_raw_read(path, *args)
      rescue Errno::ENOENT
        raise unless path.is_a?(String)
        r = EssentiaPaths.resolve(path, false)
        raise if r == path
        return essentia_raw_read(r, *args)
      end
    end
    ruby2_keywords(:read) if respond_to?(:ruby2_keywords, true)
  end

  if method_defined?(:essentia_raw_binread)
    def binread(path, *args)
      begin
        return essentia_raw_binread(path, *args)
      rescue Errno::ENOENT
        raise unless path.is_a?(String)
        r = EssentiaPaths.resolve(path, false)
        raise if r == path
        return essentia_raw_binread(r, *args)
      end
    end
    ruby2_keywords(:binread) if respond_to?(:ruby2_keywords, true)
  end

  if method_defined?(:essentia_raw_size)
    def size(path)
      begin
        return essentia_raw_size(path)
      rescue Errno::ENOENT
        raise unless path.is_a?(String)
        r = EssentiaPaths.resolve(path, false)
        raise if r == path
        return essentia_raw_size(r)
      end
    end
  end

  if method_defined?(:essentia_raw_mtime)
    def mtime(path)
      begin
        return essentia_raw_mtime(path)
      rescue Errno::ENOENT
        raise unless path.is_a?(String)
        r = EssentiaPaths.resolve(path, false)
        raise if r == path
        return essentia_raw_mtime(r)
      end
    end
  end

  if method_defined?(:essentia_raw_delete)
    def delete(*paths)
      fixed = paths.map do |p|
        if p.is_a?(String)
          r = essentia_raw_exist?(p) ? p : EssentiaPaths.resolve(p, false)
          EssentiaPaths.invalidate(r)
          r
        else
          p
        end
      end
      essentia_raw_delete(*fixed)
    end
  end
end

module FileTest
  class << self
    def exist?(path); File.exist?(path); end
    alias_method :exists?, :exist?
    def file?(path); File.file?(path); end
    def directory?(path); File.directory?(path); end
  end
end

class << Dir
  alias_method :essentia_raw_entries, :entries unless method_defined?(:essentia_raw_entries)
  alias_method :essentia_raw_glob, :glob unless method_defined?(:essentia_raw_glob)
  alias_method :essentia_raw_mkdir, :mkdir unless method_defined?(:essentia_raw_mkdir)

  def entries(path, *args)
    begin
      return essentia_raw_entries(path, *args)
    rescue Errno::ENOENT
      raise unless path.is_a?(String)
      r = EssentiaPaths.resolve(path, false)
      raise if r == path
      return essentia_raw_entries(r, *args)
    end
  end
  ruby2_keywords(:entries) if respond_to?(:ruby2_keywords, true)

  def glob(pattern, *args, &block)
    if pattern.is_a?(String) && pattern.index('\\')
      pattern = pattern.tr('\\', '/')
    end
    essentia_raw_glob(pattern, *args, &block)
  end
  ruby2_keywords(:glob) if respond_to?(:ruby2_keywords, true)

  def mkdir(path, *args)
    p = path.is_a?(String) ? EssentiaPaths.slash(path) : path
    EssentiaPaths.invalidate(p)
    essentia_raw_mkdir(p, *args)
  end
end
