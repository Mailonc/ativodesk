import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <div class="app-shell">
      <aside class="sidebar">
        <a class="brand" routerLink="/" aria-label="AtivoDesk, início">
          <span class="brand-mark">A</span>
          <span><strong>ativo<span>desk</span></strong><small>GESTÃO DE TI</small></span>
        </a>
        <div class="menu-label">MENU PRINCIPAL</div>
        <nav>
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
            <span class="nav-icon">◫</span> Visão geral
          </a>
          <a routerLink="/computadores" routerLinkActive="active">
            <span class="nav-icon">▣</span> Computadores
          </a>
          <a routerLink="/manutencoes" routerLinkActive="active">
            <span class="nav-icon">⚙</span> Manutenções
          </a>
          <a routerLink="/relatorios" routerLinkActive="active">
            <span class="nav-icon">▤</span> Relatórios
          </a>
        </nav>
        <div class="sidebar-bottom">
          <div class="help-card"><span class="help-symbol">?</span><strong>Precisa de ajuda?</strong><small>Consulte o guia do sistema no README.</small></div>
          <div class="user-card"><span class="avatar">TI</span><span><strong>Equipe de TI</strong><small>Administrador</small></span><span class="dots">•••</span></div>
        </div>
      </aside>
      <main class="main-content">
        <header class="topbar">
          <div class="breadcrumb"><span>AtivoDesk</span><span class="slash">/</span><strong>Gestão de ativos</strong></div>
          <div class="topbar-right"><span class="connection"><i></i> Sistema operacional</span><span class="top-avatar">TI</span></div>
        </header>
        <section class="page-area"><router-outlet /></section>
      </main>
    </div>
  `
})
export class AppComponent {}
