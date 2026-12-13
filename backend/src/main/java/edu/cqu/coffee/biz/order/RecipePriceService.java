package edu.cqu.coffee.biz.order;

import edu.cqu.coffee.biz.order.Models.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class RecipePriceService {
    private final JdbcTemplate db;
    public RecipePriceService(JdbcTemplate db) { this.db=db; }
    public Menu listRecipes() {
        var recipes=db.query("SELECT * FROM recipes ORDER BY base_price,id",(r,n)->new Recipe(r.getString("id"),r.getString("name"),r.getString("english_name"),r.getString("description"),r.getInt("base_price"),r.getBoolean("available"),r.getBoolean("iced_allowed"),r.getInt("version"),r.getInt("monthly_sales"),r.getString("color")));
        var options=db.query("SELECT * FROM recipe_options ORDER BY sort_order",(r,n)->new Option(r.getString("id"),r.getString("category"),r.getString("label"),r.getString("description"),r.getInt("price")));
        return new Menu(recipes,options);
    }
    public Snapshot checkAndPrice(Draft d) {
        var menu=listRecipes();
        var recipe=menu.recipes().stream().filter(x->x.id().equals(d.recipeId())).findFirst().orElseThrow(()->new BusinessException("RECIPE_UNKNOWN","饮品不存在"));
        if(!recipe.available()) throw new BusinessException("OUT_OF_STOCK","该饮品暂时售罄，请改选其他饮品");
        if(!Set.of("无糖","少糖","半糖","标准").contains(d.sweetness()) || !Set.of("冰","常温","热").contains(d.temperature())) throw new BusinessException("INVALID_OPTIONS","甜度或温度选项无效");
        if(!recipe.icedAllowed() && d.temperature().equals("冰")) throw new BusinessException("INVALID_OPTIONS","这款饮品暂不支持冰饮");
        if(d.quantity()<1 || d.quantity()>5 || d.extras()==null || d.extras().size()>2 || new HashSet<>(d.extras()).size()!=d.extras().size()) throw new BusinessException("INVALID_OPTIONS","数量为1至5杯，加料最多选择两种且不能重复");
        var size=menu.options().stream().filter(x->x.category().equals("SIZE") && x.id().equals(d.size())).findFirst().orElseThrow(()->new BusinessException("INVALID_OPTIONS","杯型无效"));
        List<Option> extras=d.extras().stream().sorted().map(id->menu.options().stream().filter(x->x.category().equals("EXTRA") && x.id().equals(id)).findFirst().orElseThrow(()->new BusinessException("INVALID_OPTIONS","加料选项无效"))).toList();
        int unit=recipe.basePrice()+size.price()+extras.stream().mapToInt(Option::price).sum();
        return new Snapshot(recipe.id(),recipe.name(),recipe.version(),size.id(),size.label(),d.sweetness(),d.temperature(),extras,recipe.basePrice(),size.price(),unit,d.quantity());
    }
}
