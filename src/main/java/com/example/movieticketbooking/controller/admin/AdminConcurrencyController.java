package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.qa.FastConcurrencyRunner;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.beans.factory.annotation.Value;
import jakarta.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Controller
@RequestMapping("/admin/concurrency")
public class AdminConcurrencyController {
    private final FastConcurrencyRunner runner;
    private final AtomicBoolean running=new AtomicBoolean();
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private volatile Snapshot snapshot=new Snapshot(null,"Chưa có lần chạy", "", "",0);
    private volatile String progress="Sẵn sàng";
    @Value("${qa.concurrency.enabled:false}") private boolean enabled;
    public AdminConcurrencyController(FastConcurrencyRunner runner){this.runner=runner;}
    private record Snapshot(FastConcurrencyRunner.Run result,String time,String error,String notice,long millis){}
    @ModelAttribute("activeMenu") public String activeMenu(){return "concurrency";}
    @GetMapping public String index(Model model){
        Snapshot snap=snapshot; boolean busy=running.get();
        List<Map<String,String>> cards=new ArrayList<>(); int passed=0;
        for(boolean same:new boolean[]{true,false}){
            var result=snap.result()==null?null:same?snap.result().same():snap.result().different();
            boolean ok=result!=null && result.success()==(same?1:2) && result.conflicts()==(same?19:0) && result.errors()==0;
            if(ok)passed++;
            Map<String,String> c=new LinkedHashMap<>();
            c.put("title",same?"20 luồng cùng đặt một ghế":"2 luồng đặt hai ghế khác nhau");
            c.put("total",same?"20":"2"); c.put("showtime",result==null?"—":String.valueOf(result.showtime()));
            c.put("seats",result==null?"—":result.seats()); c.put("success",result==null?"—":String.valueOf(result.success()));
            c.put("failure",result==null?"—":String.valueOf(result.conflicts())); c.put("errors",result==null?"—":String.valueOf(result.errors()));
            c.put("duration",result==null?"—":String.valueOf(result.millis())+" ms");
            c.put("message",result==null?"":result.message()); c.put("status",result==null?"Chưa có dữ liệu":ok?"PASS":"FAIL");
            c.put("tone",result==null?"secondary":ok?"success":"danger");
            c.put("label","Từ chối do trùng ghế"); c.put("percent",result==null?"0":String.valueOf(result.success()*100/(same?20:2))); cards.add(c);
        }
        model.addAttribute("cards",cards);model.addAttribute("passed",passed);model.addAttribute("measuredAt",snap.time());
        model.addAttribute("database",FastConcurrencyRunner.DB);model.addAttribute("enabled",enabled);model.addAttribute("running",busy);
        model.addAttribute("progress",progress);model.addAttribute("elapsed",snap.millis());model.addAttribute("qaError",snap.error());model.addAttribute("qaNotice",snap.notice());
        return "admin/concurrency/index";
    }
    @PostMapping("/run") public String run(RedirectAttributes flash){
        if(!enabled){flash.addFlashAttribute("errorMessage","Chưa bật kiểm thử web.");return "redirect:/admin/concurrency";}
        if(!running.compareAndSet(false,true))return "redirect:/admin/concurrency";
        progress="Đang chuẩn bị kiểm thử…"; snapshot=new Snapshot(null,"Đang chạy", "","",0);
        try {executor.submit(()->{
            long begin=System.nanoTime();
            try{
                var r=runner.run(p->progress=p);
                snapshot=new Snapshot(r,now(),"","Đã chạy hai kịch bản và dọn dữ liệu QA.",(System.nanoTime()-begin)/1_000_000);
                progress="Hoàn tất";
            }catch(Exception e){
                Throwable cause=e;while(cause.getCause()!=null && cause.getCause()!=cause)cause=cause.getCause();
                String detail=String.valueOf(cause.getMessage());
                // Do not expose database credentials or full JDBC URLs.
                if(cause instanceof java.sql.SQLException sql) detail="MySQL: SQLState="+sql.getSQLState()+", mã lỗi="+sql.getErrorCode()+". Kiểm tra quyền, mật khẩu và schema database test.";
                else if(!(cause instanceof IllegalStateException)) detail=cause.getClass().getSimpleName()+": kiểm tra cấu hình/schema test trong Console.";
                snapshot=new Snapshot(null,now(),detail,"",(System.nanoTime()-begin)/1_000_000);progress="Không hoàn tất";
                org.slf4j.LoggerFactory.getLogger(getClass()).warn("QA run failed: {}",cause.getClass().getSimpleName());
            }finally{running.set(false);}
        });}catch(RejectedExecutionException e){running.set(false);snapshot=new Snapshot(null,now(),"Không thể khởi chạy tác vụ.","",0);}
        return "redirect:/admin/concurrency";
    }
    private String now(){return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));}
    @PreDestroy public void shutdown(){executor.shutdown();try{if(!executor.awaitTermination(90,TimeUnit.SECONDS))executor.shutdownNow();}catch(InterruptedException e){Thread.currentThread().interrupt();executor.shutdownNow();}}
}
