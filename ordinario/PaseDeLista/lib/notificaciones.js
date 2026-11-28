import { Platform } from 'react-native';

let Notifications = null;
let handlerListo = false;

async function getNotifications() {
  if (Notifications) return Notifications;
  try {
    Notifications = await import('expo-notifications');
    if (!handlerListo && Notifications?.setNotificationHandler) {
      Notifications.setNotificationHandler({
        handleNotification: async () => ({
          shouldPlaySound: true,
          shouldSetBadge: false,
          shouldShowBanner: true,
          shouldShowList: true,
        }),
      });
      handlerListo = true;
    }
  } catch (e) {
    console.warn('Notificaciones no disponibles:', e?.message ?? e);
    Notifications = null;
  }
  return Notifications;
}

export async function pedirPermisoNotificaciones() {
  try {
    const N = await getNotifications();
    if (!N) return false;

    if (Platform.OS === 'android' && N.setNotificationChannelAsync) {
      await N.setNotificationChannelAsync('recordatorios', {
        name: 'Recordatorios',
        importance: N.AndroidImportance?.HIGH ?? 4,
      });
    }

    const { status: actual } = await N.getPermissionsAsync();
    if (actual === 'granted') return true;

    const { status } = await N.requestPermissionsAsync();
    return status === 'granted';
  } catch (e) {
    console.warn('Error pidiendo permiso de notificaciones:', e?.message ?? e);
    return false;
  }
}

/**
 * Programa notificación local a las 9:00 del día indicado (YYYY-MM-DD).
 * Si la fecha/hora ya pasó, programa en ~15 s (útil para pruebas).
 */
export async function programarRecordatorio({ titulo, cuerpo, fechaYYYYMMDD }) {
  try {
    if (!fechaYYYYMMDD) return null;

    const N = await getNotifications();
    if (!N?.scheduleNotificationAsync) return null;

    const partes = fechaYYYYMMDD.split('-').map(Number);
    if (partes.length !== 3 || partes.some((n) => Number.isNaN(n))) {
      return null;
    }

    const [y, m, d] = partes;
    const when = new Date(y, m - 1, d, 9, 0, 0);
    if (when.getTime() <= Date.now()) {
      when.setTime(Date.now() + 15_000);
    }

    const triggerType = N.SchedulableTriggerInputTypes?.DATE ?? 'date';

    return await N.scheduleNotificationAsync({
      content: {
        title: titulo,
        body: cuerpo,
        sound: true,
        ...(Platform.OS === 'android' ? { channelId: 'recordatorios' } : {}),
      },
      trigger: {
        type: triggerType,
        date: when,
      },
    });
  } catch (e) {
    console.warn('Error programando recordatorio:', e?.message ?? e);
    return null;
  }
}

export async function cancelarRecordatorio(notificationId) {
  if (!notificationId) return;
  try {
    const N = await getNotifications();
    if (!N?.cancelScheduledNotificationAsync) return;
    await N.cancelScheduledNotificationAsync(notificationId);
  } catch {
    // id inválido o ya disparado
  }
}
