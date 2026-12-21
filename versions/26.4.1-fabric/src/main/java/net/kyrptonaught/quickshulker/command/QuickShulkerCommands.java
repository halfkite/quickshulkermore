package net.kyrptonaught.quickshulker.command;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.kyrptonaught.quickshulker.QuickShulkerMod;
import net.kyrptonaught.quickshulker.config.ContainerKind;
import net.kyrptonaught.quickshulker.container.PortableContainers;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
public final class QuickShulkerCommands{
    private QuickShulkerCommands(){}
    public static void register(){CommandRegistrationCallback.EVENT.register((d,r,e)->register(d));}
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher){
        var root=Commands.literal("quickshulker").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)));
        root.then(Commands.literal("quickContainers")
            .executes(c->{var o=QuickShulkerMod.getConfig();c.getSource().sendSuccess(()->Component.literal("quickContainers = "+(!o.quickContainers?"false":o.quickContainersCreativeOnly?"creative":"true")),false);return 1;})
            .then(Commands.argument("value",StringArgument.word()).suggests(net.minecraft.commands.suggestions.SuggestLiteralString.suggestLiteral("creative","true","false")).executes(c->{
                String value=StringArgument.getString(c,"value");
                if(!value.equals("creative")&&!value.equals("true")&&!value.equals("false")){
                    c.getSource().sendFailure(Component.literal("Expected creative, true or false"));return 0;
                }
                var o=QuickShulkerMod.getConfig();o.quickContainers=!value.equals("false");o.quickContainersCreativeOnly=value.equals("creative");
                return saved(c.getSource(),"quickContainers",value);
            })));
        root.then(bool("quickContainersCreativeOnly",null));
        for(var kind:ContainerKind.values())root.then(mode(kind));
        dispatcher.register(root);
    }
    private static LiteralArgumentBuilder<CommandSourceStack> mode(ContainerKind kind){
        return Commands.literal(kind.key).executes(c->{
            int mode=kind.mode(QuickShulkerMod.getConfig());
            c.getSource().sendSuccess(()->Component.literal(kind.key+" = "+(mode==0?"creative":mode==1?"true":"false")),false);return 1;
        }).then(Commands.argument("value",StringArgument.word()).suggests(net.minecraft.commands.suggestions.SuggestLiteralString.suggestLiteral("creative","true","false")).executes(c->{
            String value=StringArgument.getString(c,"value");
            int mode=switch(value){case "creative"->0;case "true"->1;case "false"->2;default->-1;};
            if(mode<0){c.getSource().sendFailure(Component.literal("Expected creative, true or false"));return 0;}
            kind.setMode(QuickShulkerMod.getConfig(),mode);return saved(c.getSource(),kind.key,value);
        }));
    }
    private static LiteralArgumentBuilder<CommandSourceStack> bool(String name,ContainerKind kind){
        return Commands.literal(name).executes(c->{
            boolean v=kind==null?QuickShulkerMod.getConfig().quickContainersCreativeOnly:kind.enabled(QuickShulkerMod.getConfig());
            c.getSource().sendSuccess(()->Component.literal(name+" = "+v),false);return 1;
        }).then(Commands.argument("value",BooleanArgument.bool()).executes(c->{
            boolean v=BooleanArgument.getBool(c,"value");
            if(kind==null)QuickShulkerMod.getConfig().quickContainersCreativeOnly=v;else kind.set(QuickShulkerMod.getConfig(),v);
            return saved(c.getSource(),name,Boolean.toString(v));
        }));
    }
    private static int saved(CommandSourceStack source,String name,String value){
        QuickShulkerMod.config.save();PortableContainers.refresh(source.getServer());
        source.sendSuccess(()->Component.literal(name+" = "+value),true);return 1;
    }
}
