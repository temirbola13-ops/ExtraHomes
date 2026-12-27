package ru.temirbola.extrahomes;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.StringArgumentType;

import java.util.Locale;
import java.util.regex.Pattern;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class ExtraHomesClient implements ClientModInitializer {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,32}");
    private final HomeStore store = new HomeStore();

    @Override
    public void onInitializeClient() {
        store.load();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(literal("ssethome")
                .then(argument("name", StringArgumentType.word()).executes(context -> {
                    String name = StringArgumentType.getString(context, "name");
                    if (!VALID_NAME.matcher(name).matches()) {
                        feedback("Название: только английские буквы, цифры и _ (до 32 символов).");
                        return 0;
                    }
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player == null || mc.level == null) {
                        feedback("Сначала зайди в мир.");
                        return 0;
                    }
                    var pos = mc.player.position();
                    String dimension = mc.level.dimension().location().toString();
                    boolean replaced = store.put(serverKey(), name, new HomeStore.Home(pos.x, pos.y, pos.z, dimension));
                    feedback((replaced ? "Точка обновлена: " : "Точка сохранена: ") + name);
                    return 1;
                })));

            dispatcher.register(literal("shome")
                .executes(context -> {
                    var names = store.names(serverKey());
                    if (names.isEmpty()) feedback("Сохранённых точек пока нет.");
                    else feedback("Твои точки: " + String.join(", ", names));
                    return 1;
                })
                .then(argument("name", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(store.names(serverKey()), builder))
                    .executes(context -> {
                        String name = StringArgumentType.getString(context, "name");
                        HomeStore.Home home = store.get(serverKey(), name);
                        if (home == null) {
                            feedback("Точка не найдена: " + name);
                            return 0;
                        }
                        Minecraft mc = Minecraft.getInstance();
                        if (mc.player == null || mc.level == null) {
                            feedback("Сначала зайди на сервер.");
                            return 0;
                        }
                        String currentDimension = mc.level.dimension().location().toString();
                        if (!home.dimension().equals(currentDimension)) {
                            feedback("Точка находится в измерении " + home.dimension() + ". Перейди туда перед телепортацией.");
                            return 0;
                        }
                        String command = String.format(Locale.ROOT, "tp2p %.3f %.3f %.3f", home.x(), home.y(), home.z());
                        mc.player.connection.sendCommand(command);
                        feedback("Отправлена команда телепортации к точке " + name + ".");
                        return 1;
                    })));

            dispatcher.register(literal("sdelhome")
                .then(argument("name", StringArgumentType.word())
                    .suggests((context, builder) -> SharedSuggestionProvider.suggest(store.names(serverKey()), builder))
                    .executes(context -> {
                        String name = StringArgumentType.getString(context, "name");
                        if (store.remove(serverKey(), name)) {
                            feedback("Точка удалена: " + name);
                            return 1;
                        }
                        feedback("Точка не найдена: " + name);
                        return 0;
                    })));
        });
    }

    private String serverKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCurrentServer() == null) return "singleplayer";
        return mc.getCurrentServer().ip.toLowerCase(Locale.ROOT);
    }

    private void feedback(String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[ExtraHomes] " + message), false);
    }
}
