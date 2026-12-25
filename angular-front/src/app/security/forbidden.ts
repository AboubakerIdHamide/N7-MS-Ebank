import { Component } from '@angular/core';
@Component({
  selector: 'app-forbidden',
  template: '<section class="access-denied"><span class="access-denied-icon"><i class="bi bi-shield-lock"></i></span><span class="eyebrow">ACCESS CONTROL</span><h1>This area is restricted</h1><p>Your account does not have permission to open this page.</p><a routerLink="/accounts">Return to your overview <i class="bi bi-arrow-right"></i></a></section>',
  styles: [`.access-denied{max-width:480px;margin:9vh auto;padding:38px 25px;text-align:center;background:#fff;border:1px solid #e7ece7;border-radius:18px}.access-denied-icon{width:54px;height:54px;display:grid;place-items:center;margin:0 auto 18px;color:#a95651;background:#faefed;border-radius:16px;font-size:21px}.access-denied h1{margin:0;color:#263f32;font-size:24px}.access-denied p{margin:9px 0 18px;color:#7f8c82;font-size:12px}.access-denied a{color:#477453;font-size:11px;font-weight:700;text-decoration:none}`]
})
export class Forbidden {}
