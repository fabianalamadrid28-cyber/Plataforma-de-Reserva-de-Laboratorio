const BACKEND_HOST = 'plataforma-de-reserva-de-laboratorio-production.up.railway.app';
const API_BASE = `https://${BACKEND_HOST}`;
const SESSION_STORAGE_KEY = 'edulab_usuario_activo';

async function apiFetch(path, options = {}) {
  const { headers: customHeaders, body, ...rest } = options;
  const headers = {
    ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
    ...customHeaders
  };

  const response = await fetch(`${API_BASE}${path}`, {
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
    ...rest
  });

  if (response.status === 204) {
    return null;
  }

  let data = null;
  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    data = await response.json();
  } else {
    const text = await response.text();
    data = text ? { message: text } : null;
  }

  if (!response.ok) {
    throw new Error(
      data?.error || data?.message || `Error del servidor (${response.status}).`
    );
  }

  return data;
}

function normalizarEspacio(espacio) {
  return {
    ...espacio,
    descripcion: espacio.descripcion || ''
  };
}

// --- Servicio de Autenticación ---
export const authService = {
  obtenerSesionActiva() {
    try {
      const raw = localStorage.getItem(SESSION_STORAGE_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  },

  async iniciarSesion(correo, clave) {
    const usuario = await apiFetch('/api/auth/login', {
      method: 'POST',
      body: { correo, clave }
    });
    localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(usuario));
    return usuario;
  },

  async registrar(datosUsuario) {
    const usuario = await apiFetch('/api/auth/registro', {
      method: 'POST',
      body: datosUsuario
    });
    localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(usuario));
    return usuario;
  },

  async cerrarSesion() {
    localStorage.removeItem(SESSION_STORAGE_KEY);
    try {
      await apiFetch('/api/auth/logout', { method: 'POST' });
    } catch {
      // El cierre de sesión local ya se ejecutó incluso si el servidor no responde.
    }
  },

  cambiarRolRapido() {
    return null;
  }
};

// --- Servicio de Espacios y Sedes ---
export const espaciosService = {
  async obtenerSedes() {
    return (await apiFetch('/api/sedes')) || [];
  },

  async obtenerHorarios() {
    return (await apiFetch('/api/horarios')) || [];
  },

  async obtenerEspacios(idSede = null) {
    const query = idSede ? `?idSede=${encodeURIComponent(idSede)}` : '';
    const espacios = (await apiFetch(`/api/espacios${query}`)) || [];
    return espacios.map(normalizarEspacio);
  },

  async cambiarEstadoEspacio(idEspacio, nuevoEstado) {
    const actualizado = await apiFetch(`/api/espacios/${idEspacio}/estado`, {
      method: 'PUT',
      body: { estado: nuevoEstado }
    });
    return normalizarEspacio(actualizado);
  },

  async crearEspacio(nuevoEspacio) {
    const creado = await apiFetch('/api/espacios', {
      method: 'POST',
      body: nuevoEspacio
    });
    return normalizarEspacio(creado);
  }
};

// --- Servicio de Reservas ---
export const reservasService = {
  async obtenerTodas() {
    return (await apiFetch('/api/reservas')) || [];
  },

  async obtenerPorUsuario(idUsuario) {
    return (await apiFetch(`/api/reservas?usuario=${encodeURIComponent(idUsuario)}`)) || [];
  },

  async verificarDisponibilidad(idEspacio, idHorario, fecha) {
    const params = new URLSearchParams({
      idEspacio: String(idEspacio),
      idHorario: String(idHorario),
      fecha
    });
    const data = await apiFetch(`/api/reservas/disponibilidad?${params.toString()}`);
    return Boolean(data?.disponible);
  },

  async obtenerDisponibilidadFecha(idEspacio, fecha) {
    const params = new URLSearchParams({
      idEspacio: String(idEspacio),
      fecha
    });
    return (await apiFetch(`/api/reservas/disponibilidad?${params.toString()}`)) || [];
  },

  async crearReserva(datosReserva) {
    return apiFetch('/api/reservas', {
      method: 'POST',
      body: datosReserva
    });
  },

  async cancelarReserva(idReserva, idUsuario, esAdmin = false) {
    return apiFetch(`/api/reservas/${idReserva}/cancelar`, {
      method: 'PUT',
      body: { idUsuario, esAdmin }
    });
  },

  async actualizarEstado(idReserva, nuevoEstado) {
    return apiFetch(`/api/reservas/${idReserva}/estado`, {
      method: 'PUT',
      body: { estado: nuevoEstado }
    });
  }
};

export function inicializarStorage() {
  // No-op: los datos provienen del backend Spring Boot.
}
